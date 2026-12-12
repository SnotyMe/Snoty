package me.snoty.backend.authentication.keycloak

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.http.*
import io.ktor.openapi.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.routing.openapi.*
import kotlinx.serialization.Serializable
import me.snoty.backend.authentication.oidc.oidcAuthenticationResource
import me.snoty.backend.mail.MailTemplateService
import me.snoty.backend.server.routing.Resource
import me.snoty.extension.config.Config
import me.snoty.extension.error.ConflictException
import me.snoty.extension.error.InternalServerErrorException
import me.snoty.extension.error.NotImplementedException
import me.snoty.utils.http.respondStatus
import org.keycloak.admin.client.resource.RealmResource
import org.keycloak.representations.idm.UserRepresentation
import org.koin.core.Koin
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single
import org.koin.core.error.InstanceCreationException
import java.time.Instant
import java.time.temporal.ChronoUnit

@Single
@Named("keycloakOidcAuthentication")
fun keycloakOidcAuthenticationResource(koin: Koin, forOpenapi: Boolean = false) = oidcAuthenticationResource(koin, forOpenApi = forOpenapi)

@Serializable
data class KeycloakRegisterRequest(
	val email: String,
	val displayName: String,
)

@Single
@Named("keycloakAuthentication")
fun keycloakAuthenticationResource(
	koin: Koin,
	forOpenApi: Boolean = false,
) = Resource {
	val logger = KotlinLogging.logger {}
	val config: Config by koin.inject()
	val keycloakConfig: KeycloakConfig by koin.inject()
	val realmResource: RealmResource by koin.inject()

	val mailTemplateService: MailTemplateService by try {
		lazy { koin.get() }
	} catch (_: InstanceCreationException) {
		if (forOpenApi) {
			lazy { error("Keycloak Adapter is not selected") }
		} else {
			logger.info { "Mail Adapter not configured, some Keycloak endpoints will be unavailable." }
			return@Resource
		}
	}

	val onboardingMailTemplate = javaClass
		.getResource("/mail/onboarding.html")
		?.readText()
		?: error("Couldn't load Onboarding Mail template")

	route("/auth/keycloak") {
		post("/register") {
			val selfRegistrationConfig = keycloakConfig.selfRegistration
			if (selfRegistrationConfig?.enabled != true) {
				return@post call.respondStatus(NotImplementedException("Self-registration is disabled"))
			}

			val request: KeycloakRegisterRequest = call.receive()

			val user = UserRepresentation().apply {
				isEnabled = false

				username = request.email
				email = request.email
				isEmailVerified = false
				attributes = mapOf(
					"displayName" to listOf(request.displayName),
					"onboarded" to listOf("false"),
				)
			}

			val response = realmResource.users().create(user)
			when {
				response.status == HttpStatusCode.Created.value -> {
					val locationHeader = response.headers["Location"]
						?.singleOrNull()

					if (locationHeader == null) {
						logger.error { "User created but no Location header returned" }
						return@post call.respondStatus(InternalServerErrorException("Unknown error while creating user"))
					}

					val userId = (locationHeader as String).substringAfterLast("/")

					logger.info { "User '${user.email}' created with ID: $userId" }

					val jwt = JWT.create()
						.withSubject(userId)
						.withClaim("clientId", keycloakConfig.clientId)
						.withClaim("email", user.email)
						.withClaim("displayName", request.displayName)
						.withExpiresAt(Instant.now().plus(12, ChronoUnit.HOURS))
						.sign(Algorithm.HMAC256(keycloakConfig.clientSecret))

					mailTemplateService.sendMail(
						to = user.email,
						subject = "Welcome to Snoty!",
						bodyTemplate = onboardingMailTemplate,
						variables = mapOf(
							"displayName" to request.displayName,
							"email" to request.email,
							"frontendUrl" to config.frontendUrl,
							"onboardingUrl" to "${config.frontendUrl.removeSuffix("/")}/auth/onboarding?token=$jwt",
						)
					)

					return@post call.respond(HttpStatusCode.Created, userId)
				}

				response.status == HttpStatusCode.Conflict.value -> {
					logger.warn { "User with email '${user.email}' already exists" }
					return@post call.respondStatus(ConflictException("User with email '${user.email}' already exists"))
				}

				else -> {
					logger.error { "Failed to create user with email '${user.email}': ${response.status} - ${response.readEntity(String::class.java)}" }
					return@post call.respondStatus(InternalServerErrorException("Failed to create user"))
				}
			}
		}.describe {
			requestBody {
				schema = jsonSchema<KeycloakRegisterRequest>()
			}
		}
	}
}
