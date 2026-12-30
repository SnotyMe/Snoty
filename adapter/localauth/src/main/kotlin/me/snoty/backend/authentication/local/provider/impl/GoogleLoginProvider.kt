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

data class GoogleLoginProviderConfig(
	override val clientId: String,
	override val clientSecret: String,
) : OAuthClientConfig

/**
 * Uses Google's OpenID Connect userinfo endpoint, which returns standard claims:
 * `sub` (stable account ID), `email`, `email_verified` and `name`
 */
class GoogleLoginProvider(
	id: String,
	config: GoogleLoginProviderConfig,
	httpClient: HttpClient,
) : GenericOAuth2LoginProvider(
	id = id,
	displayName = "Google",
	icon = "simple-icons-google",
	httpClient = httpClient,
	config = config,
	scopes = listOf("openid", "email", "profile"),
	authorizeUrl = "https://accounts.google.com/o/oauth2/v2/auth",
	tokenUrl = "https://oauth2.googleapis.com/token",
	userInfoUrl = "https://openidconnect.googleapis.com/v1/userinfo",
	claims = ProviderClaimMappings(
		subject = "sub",
		email = "email",
		emailVerified = "email_verified",
		name = listOf("name", "email"),
	),
) {
	@Single
	class Type(
		@Named(INTERNAL_HTTP_CLIENT) private val httpClient: HttpClient,
	) : LoginProviderType<GoogleLoginProviderConfig>("google", loginProviderConfig()) {
		override fun create(instanceId: String, config: GoogleLoginProviderConfig) =
			GoogleLoginProvider(instanceId, config, httpClient)
	}
}
