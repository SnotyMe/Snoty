package me.snoty.backend.authentication.keycloak.server.resources

import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.server.routing.route
import kotlinx.serialization.Serializable
import me.snoty.backend.authentication.keycloak.KeycloakConfig
import me.snoty.backend.authentication.oidc.oidcAuthenticationResource
import me.snoty.backend.mail.MailTemplateService
import me.snoty.backend.server.routing.Resource
import org.keycloak.admin.client.resource.RealmResource
import org.koin.core.Koin
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single
import org.koin.core.error.InstanceCreationException

@Single
@Named("keycloakOidcAuthentication")
fun keycloakOidcAuthenticationResource(koin: Koin, forOpenapi: Boolean = false) =
	oidcAuthenticationResource(koin, forOpenApi = forOpenapi)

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
	val keycloakConfig: Lazy<KeycloakConfig> = koin.inject()
	val realmResource: Lazy<RealmResource> = koin.inject()

	val mailTemplateService: Lazy<MailTemplateService> = try {
		val instance: MailTemplateService = koin.get()
		lazy { instance }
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
		registerRoute(
			realmResource = realmResource,
			mailTemplateService = mailTemplateService,
			config = koin.get(),
			keycloakConfig = keycloakConfig,
			onboardingMailTemplate = onboardingMailTemplate,
		)
	}
}
