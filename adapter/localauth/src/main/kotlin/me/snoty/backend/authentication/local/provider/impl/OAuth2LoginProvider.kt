package me.snoty.backend.authentication.local.provider.impl

import io.ktor.client.HttpClient
import me.snoty.backend.authentication.local.provider.LoginProviderType
import me.snoty.backend.authentication.local.provider.ProviderClaimMappings
import me.snoty.backend.authentication.local.provider.loginProviderConfig
import me.snoty.backend.authentication.local.provider.stereotype.GenericOAuth2LoginProvider
import me.snoty.backend.authentication.local.provider.stereotype.OAuthClientConfig
import me.snoty.backend.utils.http.INTERNAL_HTTP_CLIENT
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single

data class OAuth2LoginProviderConfig(
	val displayName: String,
	override val clientId: String,
	override val clientSecret: String,
	val scopes: List<String>,
	val authorizeUrl: String,
	val tokenUrl: String,
	val userInfoUrl: String,
	val claims: ProviderClaimMappings,
) : OAuthClientConfig

class OAuth2LoginProvider {
	@Single
	class Type(
		@Named(INTERNAL_HTTP_CLIENT) private val httpClient: HttpClient,
	) : LoginProviderType<OAuth2LoginProviderConfig>("oauth2", loginProviderConfig()) {
		override fun create(instanceId: String, config: OAuth2LoginProviderConfig) =
			GenericOAuth2LoginProvider(
				instanceId,
				displayName = config.displayName,
				icon = "lucide-users-round-collaboration",
				httpClient = httpClient,
				config = config,
				scopes = config.scopes,
				authorizeUrl = config.authorizeUrl,
				tokenUrl = config.tokenUrl,
				userInfoUrl = config.userInfoUrl,
				claims = config.claims,
			)
	}
}
