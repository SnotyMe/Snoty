package me.snoty.backend.server.resources.wiring.credential

import io.ktor.http.HttpStatusCode
import io.ktor.openapi.jsonSchema
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.RoutingContext
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.openapi.describe
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import kotlinx.serialization.json.Json
import me.snoty.backend.authentication.Role
import me.snoty.backend.utils.getUser
import me.snoty.backend.utils.requireAnyRole
import me.snoty.backend.wiring.credential.CredentialDefinitionRegistryInternal
import me.snoty.backend.wiring.credential.CredentialServiceInternal
import me.snoty.backend.wiring.credential.dto.CredentialScope
import me.snoty.backend.wiring.credential.dto.EnumeratedCredentialDto
import me.snoty.extension.error.BadRequestException
import me.snoty.extension.error.ForbiddenException
import me.snoty.extension.error.NotFoundException
import me.snoty.utils.http.respondStatus
import org.koin.ktor.ext.get as getDependency

@Suppress("detekt:LongMethod") // may be fixed at some point
fun Route.credentialResource() = route("credential") {
	val credentialDefinitionRegistry: CredentialDefinitionRegistryInternal = getDependency()
	val credentialService: CredentialServiceInternal = getDependency()
	val json: Json = getDependency()

	post {
		val user = call.getUser()
		val credentialCreateDto: CredentialCreateDto = call.receive()

		if (credentialCreateDto.scope != CredentialScope.USER) call.requireAnyRole(Role.ADMIN, Role.MANAGE_CREDENTIALS)

		val created = credentialService.create(
			userId = user.id,
			scope = credentialCreateDto.scope,
			role = credentialCreateDto.role,
			name = credentialCreateDto.name,
			credentialType = credentialCreateDto.type,
			data = credentialCreateDto.data.convertToCredential(json, credentialDefinitionRegistry, credentialCreateDto.type),
		)

		call.respond(HttpStatusCode.Created, created)
	}

	route("{id}") {
		fun RoutingContext.parseCredentialId() = call.parameters["id"] ?: throw BadRequestException("Missing credential ID")

		get {
			val credentialId = parseCredentialId()
			val user = call.getUser()

			val credential = credentialService.get(userId = user.id, credentialId = credentialId)
				?: return@get call.respondStatus(NotFoundException("Credential not found"))

			call.respond(credential)
		}

		put {
			val credentialId = parseCredentialId()
			val user = call.getUser()
			val credentialUpdateDto: CredentialUpdateDto = call.receive()

			val existing = credentialService.resolve(userId = user.id, credentialId = credentialId)
				?: return@put call.respondStatus(NotFoundException("Credential not found"))

			val updated = credentialService.update(
				userId = user.id,
				existing,
				name = credentialUpdateDto.name,
				data = credentialUpdateDto.data.convertToCredential(json, credentialDefinitionRegistry, existing.type),
			)

			call.respond(updated)
		}

		delete {
			val credentialId = parseCredentialId()
			val user = call.getUser()

			val resolved = credentialService.resolve(
				userId = user.id,
				credentialId = credentialId,
			) ?: return@delete call.respondStatus(NotFoundException("Credential not found"))

			val accessible = credentialService.get(
				userId = user.id,
				credentialId = resolved.id,
			) ?: return@delete call.respondStatus(NotFoundException("Credential not found"))

			if (accessible.data == null) return@delete call.respondStatus(ForbiddenException("Cannot delete this credential"))

			val deleted = credentialService.delete(resolved)

			if (!deleted) {
				return@delete call.respondStatus(NotFoundException("Credential not found"))
			}

			call.respond(HttpStatusCode.NoContent)
		}
	}

	get("overview") {
		val user = call.getUser()

		val credentials = credentialService.listDefinitionsWithStatistics(userId = user.id)

		call.respond(credentials)
	}

	get("search") {
		val user = call.getUser()
		val credentialType = call.queryParameters["type"]

		val credentials = credentialService.listCredentials(userId = user.id, credentialType = credentialType)

		call.respond(credentials)
	}

	route("{credentialType}") {
		get("enumerate") {
			val user = call.getUser()
			val credentialType = call.parameters["credentialType"]
				?: return@get call.respondStatus(BadRequestException("Missing credential type"))

			val credentials = credentialService.enumerateCredentials(userId = user.id, credentialType = credentialType)

			call.respond(credentials)
		}.describe {
			responses {
				HttpStatusCode.OK {
					schema = jsonSchema<List<EnumeratedCredentialDto>>()
				}
			}
		}

		get("list") {
			val user = call.getUser()
			val credentialType = call.parameters["credentialType"]
				?: return@get call.respondStatus(BadRequestException("Missing credential type"))

			val credentials = credentialService.listCredentials(userId = user.id, credentialType = credentialType)

			call.respond(credentials)
		}
	}
}.describe {
	tag("credential")
}
