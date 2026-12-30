package me.snoty.backend.authentication.oidc

import com.auth0.jwt.JWT
import io.github.oshai.kotlinlogging.KLogger
import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.http.parameters
import io.ktor.openapi.jsonSchema
import io.ktor.serialization.JsonConvertException
import io.ktor.server.auth.OAuthAccessTokenResponse
import io.ktor.server.auth.OAuthServerSettings
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.authentication
import io.ktor.server.response.ApplicationResponse
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.response.respondRedirect
import io.ktor.server.response.respondText
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.openapi.describe
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import me.snoty.backend.server.routing.Resource
import me.snoty.backend.utils.http.INTERNAL_HTTP_CLIENT
import me.snoty.extension.error.BadRequestException
import me.snoty.extension.error.InternalServerErrorException
import me.snoty.extension.error.UnauthorizedException
import me.snoty.utils.http.respondStatus
import org.koin.core.Koin
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single
import org.koin.core.qualifier.named

@Serializable
data class OAuth2TokenResponse(
	@SerialName("access_token")
	val accessToken: String,
	@SerialName("token_type")
	val tokenType: String,
	@SerialName("expires_in")
	val expiresIn: Long,
	@SerialName("refresh_token")
	val refreshToken: String?,
	// used to sign-out without redirects
	@SerialName("id_token")
	val idToken: String?,
) {
	fun appendToCookies(response: ApplicationResponse) {
		response.cookies.append("access_token", accessToken)
		if (refreshToken != null)
			response.cookies.append("refresh_token", refreshToken)
	}
}

@Single
@Named("oidcAuthentication")
fun oidcAuthenticationResource(
	koin: Koin,
	forOpenApi: Boolean = false,
) = Resource {
	val logger = KotlinLogging.logger {}
	val authConfig: Lazy<OidcConfig> = koin.inject()
	val serverSettings: Lazy<OAuthServerSettings.OAuth2ServerSettings> = koin.inject()

	val httpClient = koin.get<HttpClient>(named(INTERNAL_HTTP_CLIENT)).config {
		expectSuccess = false
	}
	route("auth") {
		tokenRoute(logger, httpClient, authConfig, serverSettings)

		refreshRoute(logger, httpClient, authConfig, serverSettings)

		authenticate("jwt-auth") {
			logoutRoute(httpClient, authConfig)
		}

		// everything below this if will only run if the adapter is actually selected
		if (forOpenApi) return@route

		authenticate(OIDC) {
			get("/login") {}
			get("/callback") {
				val principal = call.authentication.principal<OAuthAccessTokenResponse.OAuth2>()
					?: return@get call.respondRedirect("/login")

				call.response.cookies.append(
					name = "access_token",
					value = principal.accessToken,
					path = "/",
				)
				call.respondText(principal.accessToken)
			}
		}
	}.describe {
		tag("auth")
	}
}

private fun Route.logoutRoute(
	httpClient: HttpClient,
	authConfig: Lazy<OidcConfig>,
) = post("/logout") {
	val idToken = call.queryParameters["id_token"]
		?: return@post call.respondStatus(BadRequestException("ID token is missing"))
	val response = httpClient.get("${authConfig.value.logoutUrl}?id_token_hint=$idToken") {
		contentType(ContentType.Application.FormUrlEncoded)
		parameter("id_token_hint", idToken)
	}
	call.respondBytes(contentType = ContentType.Application.Json, bytes = response.bodyAsBytes())
}.describe {
	parameters {
		query("id_token") {
			this.schema = jsonSchema<String>()
			this.description =
				"The ID token received from the OIDC provider, used to sign the user out of the OIDC provider as well"
			this.required = true
		}
	}
}

private fun Route.refreshRoute(
	logger: KLogger,
	httpClient: HttpClient,
	authConfig: Lazy<OidcConfig>,
	serverSettings: Lazy<OAuthServerSettings.OAuth2ServerSettings>,
) = post("/refresh") {
	val authConfig = authConfig.value

	val refreshToken = call.queryParameters["refresh_token"]
		?: return@post call.respondStatus(BadRequestException("Refresh token is missing"))

	val refreshTokenJwt = JWT.decode(refreshToken)
	val clientId = refreshTokenJwt.claims["azp"]?.asString()
		?: authConfig.clientId

	val response = httpClient.submitForm(
		url = serverSettings.value.accessTokenUrl,
		formParameters = parameters {
			set("grant_type", "refresh_token")
			set("refresh_token", refreshToken)
			set("client_id", clientId)
			set("client_secret", authConfig.clientSecret)
		},
	)

	if (response.status.isSuccess()) {
		val token = response.body<OAuth2TokenResponse>()
		token.appendToCookies(call.response)

		return@post call.respond(token)
	} else {
		val message = response.bodyAsText()
		logger.debug {
			"Failed to refresh token: ${response.status} $message"
		}
		return@post call.respondStatus(UnauthorizedException("Failed to refresh token"))
	}
}.describe {
	parameters {
		query("refresh_token") {
			this.schema = jsonSchema<String>()
			this.description =
				"The refresh token received from the OIDC provider, used to obtain a new access token without requiring the user to re-authenticate"
			this.required = true
		}
	}

	responses {
		HttpStatusCode.OK {
			description =
				"Successfully obtained a new access token, the response body will contain the new token information"
			schema = jsonSchema<OAuth2TokenResponse>()
		}
	}
}

private fun Route.tokenRoute(
	logger: KLogger,
	httpClient: HttpClient,
	authConfig: Lazy<OidcConfig>,
	serverSettings: Lazy<OAuthServerSettings.OAuth2ServerSettings>,
) = post("/token") {
	val authConfig = authConfig.value

	val code = call.queryParameters["code"]
		?: return@post call.respondStatus(BadRequestException("Code is missing"))
	val redirectUrl = call.queryParameters["redirect_url"]
		?: return@post call.respondStatus(BadRequestException("Redirect URL is missing"))
	val response = httpClient.submitForm(
		url = serverSettings.value.accessTokenUrl,
		formParameters = parameters {
			set("grant_type", "authorization_code")
			set("code", code)
			set("redirect_uri", redirectUrl)
			set("client_id", authConfig.clientId)
			set("client_secret", authConfig.clientSecret)
		},
	) {
		header(HttpHeaders.Accept, ContentType.Application.Json.toString())
	}
	if (!response.status.isSuccess()) {
		val message = response.bodyAsText()
		logger.error {
			"Failed to get token: ${response.status} $message"
		}
		return@post call.respondStatus(UnauthorizedException("Failed to get token"))
	}
	val token = try {
		response.body<OAuth2TokenResponse>()
	} catch (e: JsonConvertException) {
		val bodyAsText = response.bodyAsText()
		logger.error {
			"Failed to parse token response: ${e.message} - $bodyAsText"
		}
		return@post call.respondStatus(InternalServerErrorException("Failed to get token"))
	}
	token.appendToCookies(call.response)
	call.respond(token)
}.describe {
	parameters {
		query("code") {
			this.schema = jsonSchema<String>()
			this.description =
				"The authorization code received from the OIDC provider after a successful authentication"
			this.required = true
		}
		query("redirect_url") {
			this.schema = jsonSchema<String>()
			this.description =
				"The redirect URL used in the authentication request, must match the one used in the initial request"
			this.required = true
		}
	}

	responses {
		HttpStatusCode.Unauthorized {
			description = "Failed to get token from OIDC provider, check the response body for more details"
		}
		HttpStatusCode.BadRequest {
			description = "Missing required query parameters"
		}
	}
}
