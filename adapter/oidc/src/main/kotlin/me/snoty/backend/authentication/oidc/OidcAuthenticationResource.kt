package me.snoty.backend.authentication.oidc

import com.auth0.jwt.JWT
import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.client.request.forms.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.openapi.*
import io.ktor.serialization.*
import io.ktor.server.auth.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.routing.openapi.*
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
	val authConfig: OidcConfig by koin.inject()
	val serverSettings: OAuthServerSettings.OAuth2ServerSettings by koin.inject()

	val httpClient = koin.get<HttpClient>(named(INTERNAL_HTTP_CLIENT)).config {
		expectSuccess = false
	}
	route("auth") {
		post("/token") {
			val code = call.queryParameters["code"]
				?: return@post call.respondStatus(BadRequestException("Code is missing"))
			val redirectUrl = call.queryParameters["redirect_url"]
				?: return@post call.respondStatus(BadRequestException("Redirect URL is missing"))
			val response = httpClient.submitForm(
				url = serverSettings.accessTokenUrl,
				formParameters = parameters {
					set("grant_type", "authorization_code")
					set("code", code)
					set("redirect_uri", redirectUrl)
					set("client_id", authConfig.clientId)
					set("client_secret", authConfig.clientSecret)
				}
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

		post("/refresh") {
			val refreshToken = call.queryParameters["refresh_token"]
				?: return@post call.respondStatus(BadRequestException("Refresh token is missing"))

			val refreshTokenJwt = JWT.decode(refreshToken)
			val clientId = refreshTokenJwt.claims["azp"]?.asString()
				?: authConfig.clientId

			val response = httpClient.submitForm(
				url = serverSettings.accessTokenUrl,
				formParameters = parameters {
					set("grant_type", "refresh_token")
					set("refresh_token", refreshToken)
					set("client_id", clientId)
					set("client_secret", authConfig.clientSecret)
				}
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

		authenticate("jwt-auth") {
			post("/logout") {
				val idToken = call.queryParameters["id_token"]
					?: return@post call.respondStatus(BadRequestException("ID token is missing"))
				val response = httpClient.get("${authConfig.logoutUrl}?id_token_hint=$idToken") {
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
