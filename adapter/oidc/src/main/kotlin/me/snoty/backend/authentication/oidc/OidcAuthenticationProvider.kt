package me.snoty.backend.authentication.oidc

import com.auth0.jwk.UrlJwkProvider
import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.OAuthServerSettings
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.jwt.jwt
import io.ktor.server.auth.oauth
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import me.snoty.backend.authentication.AuthenticationProvider
import me.snoty.backend.authentication.Role
import me.snoty.backend.authentication.User
import me.snoty.backend.authentication.UserDetails
import me.snoty.backend.utils.http.INTERNAL_HTTP_CLIENT
import me.snoty.backend.utils.parseAuthHeader
import me.snoty.core.user.UserId
import me.snoty.extension.config.Config
import me.snoty.extension.error.UnauthorizedException
import me.snoty.utils.http.respondStatus
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single
import java.net.URI

const val OIDC = "oidc"

@Single
open class OidcAuthenticationProvider(
	private val config: Config,
	private val oidcConfig: OidcConfig,
	private val oidcProvider: OAuthServerSettings.OAuth2ServerSettings,
	@Named(INTERNAL_HTTP_CLIENT) private val httpClient: HttpClient,
) : AuthenticationProvider {
	private val logger = KotlinLogging.logger {}

	override suspend fun getUserById(userId: UserId): User? {
		logger.warn { "OIDC provider does not support getting User by ID" }
		return null
	}

	override suspend fun getRolesById(userId: UserId): List<Role> {
		logger.warn { "OIDC provider does not support getting Roles by ID" }
		return emptyList()
	}

	private suspend fun getUserInfo(token: String): JsonObject =
		httpClient.get(oidcConfig.userInfoUrl) {
			bearerAuth(token)
		}.body()

	override suspend fun getUserDetails(userId: UserId, token: String): UserDetails {
		val response = getUserInfo(token)
		logger.trace { "OIDC User Info: $response" }

		return UserDetails(
			id = userId,
			email = response[oidcConfig.claimMappings.email]?.jsonPrimitive?.content ?: "",
			displayName = response[oidcConfig.claimMappings.displayName]?.jsonPrimitive?.content,
		)
	}

	override suspend fun getRolesByToken(token: String): List<Role> {
		val response = getUserInfo(token)
		val remoteRoles = runCatching {
			response[oidcConfig.claimMappings.roles]?.jsonArray?.toList()?.map { it.jsonPrimitive.content }
		}
			.onFailure { exception ->
				logger.error(exception) { "Couldn't get user roles" }
			}
			.getOrNull()
			?: emptyList()

		return remoteRoles.mapToSnotyRoles()
	}

	protected fun List<String>.mapToSnotyRoles() = this.mapNotNull {
		oidcConfig.roleMappings.getOrDefault(it, null)
	}.map { Role(it) }

	override fun configureKtor(application: Application): Unit = with(application) {
		install(Authentication) {
			oauth(OIDC) {
				client = httpClient
				providerLookup = { oidcProvider }
				urlProvider = { "${config.publicHost}/auth/callback" }
			}
			jwt("jwt-auth") {
				authHeader { call ->
					call.request.parseAuthHeader()
				}
				verifier(
					UrlJwkProvider(URI(oidcConfig.certUrl).toURL()),
					oidcConfig.issuerUrl,
				)
				challenge { _, _ ->
					call.respondStatus(UnauthorizedException("JWT is invalid"))
				}
				validate { credential ->
					JWTPrincipal(credential.payload)
				}
			}
		}
	}
}
