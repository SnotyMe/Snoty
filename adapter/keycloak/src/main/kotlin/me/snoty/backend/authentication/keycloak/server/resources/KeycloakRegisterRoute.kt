package me.snoty.backend.authentication.keycloak.server.resources

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.http.HttpStatusCode
import io.ktor.openapi.jsonSchema
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.openapi.describe
import io.ktor.server.routing.post
import me.snoty.backend.authentication.keycloak.KeycloakConfig
import me.snoty.backend.mail.MailTemplateService
import me.snoty.extension.config.Config
import me.snoty.extension.error.ConflictException
import me.snoty.extension.error.InternalServerErrorException
import me.snoty.extension.error.NotImplementedException
import me.snoty.utils.http.respondStatus
import org.keycloak.admin.client.resource.RealmResource
import org.keycloak.representations.idm.UserRepresentation
import java.time.Instant
import java.time.temporal.ChronoUnit

fun Route.registerRoute(
	realmResource: Lazy<RealmResource>,
	mailTemplateService: Lazy<MailTemplateService>,
	config: Config,
	keycloakConfig: Lazy<KeycloakConfig>,
	onboardingMailTemplate: String,
) = post("register") {
	val logger = KotlinLogging.logger {}

	val realmResource = realmResource.value
	val keycloakConfig = keycloakConfig.value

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

			sendOnboardingMail(
				mailTemplateService = mailTemplateService.value,
				config = config,
				keycloakConfig = keycloakConfig,
				user = user,
				request = request,
				userId = userId,
				onboardingMailTemplate = onboardingMailTemplate,
			)

			return@post call.respond(HttpStatusCode.Created, userId)
		}

		response.status == HttpStatusCode.Conflict.value -> {
			logger.warn { "User with email '${user.email}' already exists" }
			return@post call.respondStatus(ConflictException("User with email '${user.email}' already exists"))
		}

		else -> {
			logger.error {
				"Failed to create user with email '${user.email}': ${response.status} - ${response.readEntity(String::class.java)}"
			}
			return@post call.respondStatus(InternalServerErrorException("Failed to create user"))
		}
	}
}.describe {
	requestBody {
		schema = jsonSchema<KeycloakRegisterRequest>()
	}
}

private fun sendOnboardingMail(
	mailTemplateService: MailTemplateService,
	config: Config,
	keycloakConfig: KeycloakConfig,
	user: UserRepresentation,
	request: KeycloakRegisterRequest,
	userId: String,
	onboardingMailTemplate: String,
) {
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
		),
	)
}
