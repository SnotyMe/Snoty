package me.snoty.backend.server.resources

import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.openapi.Components
import io.ktor.openapi.GenericElement
import io.ktor.openapi.JsonSchema
import io.ktor.openapi.OpenApiDoc
import io.ktor.openapi.OpenApiInfo
import io.ktor.openapi.Server
import io.ktor.openapi.jsonSchema
import io.ktor.server.auth.authenticate
import io.ktor.server.plugins.swagger.swaggerUI
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.openapi.OpenApiDocSource
import io.ktor.server.routing.openapi.describe
import io.ktor.server.routing.openapi.plus
import kotlinx.serialization.json.Json
import me.snoty.backend.authentication.Role
import me.snoty.backend.build.BuildInfo
import me.snoty.backend.server.ServerConfig
import me.snoty.backend.server.plugins.RbacPlugin
import me.snoty.backend.server.routing.API_BASE_PATH
import me.snoty.backend.server.routing.Resource
import me.snoty.extension.config.Environment
import me.snoty.extension.injection.getFromAllScopes
import org.koin.core.Koin
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single
import org.koin.ktor.ext.get as getDependency

@Single
@Named("openApiResource")
fun openApiResource(environment: Environment, serverConfig: ServerConfig) = Resource {
	val apiRoot = this

	val openApiEnabled = serverConfig.openApi.enabled ?: environment.isDev()
	if (!openApiEnabled) return@Resource

	val koin: Koin = getDependency()

	val openApiAuthorized = serverConfig.openApi.authorized ?: environment.isProd()
	if (openApiAuthorized) {
		authenticate("jwt-auth") {
			install(RbacPlugin) {
				roles = setOf(Role.ADMIN)
			}

			openApiRoute(koin, apiRoot)
		}
	} else {
		openApiRoute(koin, apiRoot)
	}
}

private fun Route.openApiRoute(koin: Koin, apiRoot: Route) {
	val buildInfo: BuildInfo = getDependency()
	val extraSchemas: List<JsonSchema> = koin.getFromAllScopes()

	val info = OpenApiInfo(title = buildInfo.application, version = buildInfo.version)
	val components = Components(
		schemas = extraSchemas.associateBy { it.title ?: error("All extra schemas must have a title") },
	)

	val openApiJson = Json {
		prettyPrint = true
		encodeDefaults = false
	}

	get("/openapi.json") {
		var doc = OpenApiDoc(
			info = info,
			servers = listOf(Server(url = API_BASE_PATH)),
			components = components,
		) + apiRoot.descendants()
		val paths = doc.paths.mapKeys { [key, _] ->
			key.substringAfter(API_BASE_PATH)
		}.toSortedMap()
		doc = doc.copy(paths = paths)
		call.respondText(openApiJson.encodeToString(doc), contentType = ContentType.Application.Json)
	}.describe {
		responses {
			HttpStatusCode.OK {
				schema = jsonSchema<GenericElement>()
			}
		}
	}

	swaggerUI(path = "/swagger") {
		this.info = info
		this.components = components
		this.source = OpenApiDocSource.Routing(ContentType.Application.Json)
	}
}
