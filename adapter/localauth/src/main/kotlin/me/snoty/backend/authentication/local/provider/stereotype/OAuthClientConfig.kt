package me.snoty.backend.authentication.local.provider.stereotype

/** Fields every OAuth2-based provider config has */
interface OAuthClientConfig {
	val clientId: String
	val clientSecret: String
}
