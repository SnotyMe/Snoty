package me.snoty.backend.dev.authentication

import io.github.oshai.kotlinlogging.KotlinLogging
import jakarta.ws.rs.core.Response
import me.snoty.backend.dev.randomString
import org.keycloak.admin.client.resource.RealmsResource
import org.keycloak.representations.idm.ClientRepresentation
import org.keycloak.representations.idm.ProtocolMapperRepresentation
import org.keycloak.representations.idm.RealmRepresentation
import org.keycloak.representations.userprofile.config.UPAttribute
import org.keycloak.representations.userprofile.config.UPAttributePermissions
import kotlin.time.Duration.Companion.days

class KeycloakConfigurer(private var realmsResource: RealmsResource, private var realmName: String) {
	private val logger = KotlinLogging.logger {}

	/**
	 * Configures the realm, first validates if the realm exists and if none exists, creates the realm.
	 */
	fun configure(vararg extraRedirectUris: String): KeycloakConfigurationResult {
		val realms = realmsResource.findAll()
		if (realms.stream().noneMatch { realm: RealmRepresentation -> realm.realm == realmName }) {
			logger.info { "Realm $realmName does not exist yet, creating..." }
			createRealm(realmName, realmsResource)
		}
		return updateRealm(*extraRedirectUris)
	}

	private fun createRealm(realmName: String?, realmsResource: RealmsResource?) {
		val realmRepresentation = RealmRepresentation()
		realmRepresentation.displayName = realmName
		realmRepresentation.id = realmName
		realmRepresentation.realm = realmName
		realmRepresentation.isEnabled = false

		realmsResource!!.create(realmRepresentation)
		logger.info { "Created realm '$realmName'" }
	}

	private fun updateRealm(vararg extraRedirectUris: String): KeycloakConfigurationResult {
		val realmRepresentation = RealmRepresentation().apply {
			isBruteForceProtected = true
			isEnabled = true
			isRegistrationAllowed = true
			isEditUsernameAllowed = true
			// avoids browser-side https enforcement
			browserSecurityHeaders = mapOf("strictTransportSecurity" to "")
			ssoSessionIdleTimeout = 7.days.inWholeSeconds.toInt()
			ssoSessionMaxLifespan = 30.days.inWholeSeconds.toInt()
			accessTokenLifespan = 1.days.inWholeSeconds.toInt()
		}
		val realmResource = realmsResource.realm(realmName)
		realmResource.update(realmRepresentation)

		val userProfileResource = realmResource.users().userProfile()
		val userProfileConfig = userProfileResource.configuration

		val attributes = userProfileConfig.attributes
			.orEmpty()
			.filterNot { it.name == "firstName" || it.name == "lastName" }
			.associateBy { it.name }
			.toMutableMap()

		attributes.putIfAbsent("displayName", UPAttribute().apply {
			name = "displayName"
			displayName = "Display Name"
			validations = mapOf(
				"length" to mapOf(
					"min" to 2,
					"max" to 100
				)
			)
			permissions = UPAttributePermissions(setOf("user", "admin"), setOf("user", "admin"))
		})
		attributes.putIfAbsent("onboarded", UPAttribute().apply {
			name = "onboarded"
			displayName = "Onboarded"
			permissions = UPAttributePermissions(setOf("admin"), setOf("admin"))
		})
		userProfileConfig.attributes = attributes.values.toList()

		userProfileResource.update(userProfileConfig)

		fun ProtocolMapperRepresentation.configureDisplayName() = apply {
			name = "displayName"
			protocol = "openid-connect"
			protocolMapper = "oidc-usermodel-attribute-mapper"
			config = mapOf(
				"claim.name" to "displayName",
				"user.attribute" to "displayName",
				"id.token.claim" to "true",
				"access.token.claim" to "true",
				"userinfo.token.claim" to "true",
			)
		}

		val profileProtocolMappers = realmResource.clientScopes()
			.findAll()
			.single { it.name == "profile" }
			.let { realmResource.clientScopes().get(it.id) }
			.protocolMappers

		profileProtocolMappers
			.mappers
			.singleOrNull { it.name == "displayName" }
			?.let { profileProtocolMappers.update(it.id, it.configureDisplayName()) }
			?: profileProtocolMappers.createMapper(
				ProtocolMapperRepresentation().configureDisplayName()
			)

		val clientsResource = realmResource.clients()
		val publicClient = clientsResource.findByClientId("snoty-public").firstOrNull() ?: let {
			logger.info { "Client 'snoty-public' does not exist yet, creating..." }
			ClientRepresentation().apply {
				clientId = "snoty-public"
				isPublicClient = true
				isDirectAccessGrantsEnabled = true
				redirectUris = listOf("http://localhost:3000/*", *extraRedirectUris)

				val response = clientsResource.create(this)
				if (response.statusInfo.family != Response.Status.Family.SUCCESSFUL) {
					logger.error { "Error creating client: HTTP ${response.status} - ${response.readEntity(String::class.java)}" }
				} else {
					logger.info { "Created client 'snoty-public'" }
				}
			}
		}
		val client = (clientsResource.findByClientId("snoty").firstOrNull() ?: let {
			logger.info { "Client 'snoty' does not exist yet, creating..." }
			ClientRepresentation().apply {
				clientId = "snoty"
				secret = randomString(64)
				isPublicClient = false
				isDirectAccessGrantsEnabled = true
				isServiceAccountsEnabled = true
				redirectUris = listOf("http://localhost:8080/*", "http://localhost:5173/*", "http://localhost:3000/*", *extraRedirectUris)
				protocolMappers = listOf(ProtocolMapperRepresentation().apply {
					name = "Group Mapper"
					protocol = "openid-connect"
					protocolMapper = "oidc-group-membership-mapper"
					// https://github.com/keycloak/keycloak/blob/main/services/src/main/java/org/keycloak/protocol/oidc/mappers/OIDCAttributeMapperHelper.java#L57
					config = mapOf(
						"full-path" to false.toString(),
						"claim.name" to "groups",
						"id.token.claim" to true.toString(),
						"access.token.claim" to true.toString(),
						"userinfo.token.claim" to true.toString()
					)
				})

				val response = clientsResource.create(this)
				if (response.statusInfo.family != Response.Status.Family.SUCCESSFUL) {
					logger.error { "Error creating client: HTTP ${response.status} - ${response.readEntity(String::class.java)}" }
				} else {
					logger.info { "Created client 'snoty'" }
				}
			}
			// we have to fetch the client manually because Keycloak doesn't return the created client
			clientsResource.findByClientId("snoty").single()
		})
		val clientResource = clientsResource.get(client.id)

		val kcAdminApiClientScope = realmResource.clientScopes().findAll().single { it.name == "kc-admin-api" }
		clientResource.addDefaultClientScope(kcAdminApiClientScope.id)

		val serviceAccountUser = clientResource.serviceAccountUser

		val realmManagementId = clientsResource
			.findByClientId("realm-management")
			.single()
			.id

		val rolesToAssign = clientsResource.get(realmManagementId)
			.roles()
			.list()
			.filter { it.name in listOf("view-users", "query-users", "manage-users", "view-identity-providers") }
		realmResource.users()
			.get(serviceAccountUser.id)
			.roles()
			.clientLevel(realmManagementId)
			.add(rolesToAssign)

		return KeycloakConfigurationResult(publicClient.clientId, client.clientId, client.secret)
	}
}
