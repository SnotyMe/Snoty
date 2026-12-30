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

data class DiscordLoginProviderConfig(
	override val clientId: String,
	override val clientSecret: String,
) : OAuthClientConfig

/**
 * `/users/@me` returns `email` and `verified` directly when the `email` scope is granted
 * `global_name` is the display name; `username` is the unique handle and always present
 */
class DiscordLoginProvider(
	id: String,
	config: DiscordLoginProviderConfig,
	httpClient: HttpClient,
) : GenericOAuth2LoginProvider(
	id = id,
	displayName = "Discord",
	icon = "simple-icons-discord",
	httpClient = httpClient,
	config = config,
	scopes = listOf("identify", "email"),
	authorizeUrl = "https://discord.com/oauth2/authorize",
	tokenUrl = "https://discord.com/api/oauth2/token",
	userInfoUrl = "https://discord.com/api/users/@me",
	claims = ProviderClaimMappings(
		subject = "id",
		email = "email",
		emailVerified = "verified",
		name = listOf("global_name", "username"),
	),
) {
	@Single
	class Type(
		@Named(INTERNAL_HTTP_CLIENT) private val httpClient: HttpClient,
	) : LoginProviderType<DiscordLoginProviderConfig>("discord", loginProviderConfig()) {
		override fun create(instanceId: String, config: DiscordLoginProviderConfig) =
			DiscordLoginProvider(instanceId, config, httpClient)
	}
}
