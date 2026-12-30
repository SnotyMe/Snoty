package me.snoty.backend.authentication.local.provider.impl

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.accept
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.http.ContentType
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import me.snoty.backend.authentication.local.provider.ExternalIdentity
import me.snoty.backend.authentication.local.provider.LoginProviderException
import me.snoty.backend.authentication.local.provider.LoginProviderType
import me.snoty.backend.authentication.local.provider.ProviderClaimMappings
import me.snoty.backend.authentication.local.provider.loginProviderConfig
import me.snoty.backend.authentication.local.provider.stereotype.GenericOAuth2LoginProvider
import me.snoty.backend.authentication.local.provider.stereotype.OAuthClientConfig
import me.snoty.backend.utils.http.INTERNAL_HTTP_CLIENT
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single

data class GitHubLoginProviderConfig(
	override val clientId: String,
	override val clientSecret: String,
) : OAuthClientConfig

class GitHubLoginProvider(
	id: String,
	config: GitHubLoginProviderConfig,
	private val httpClient: HttpClient,
) : GenericOAuth2LoginProvider(
	id = id,
	displayName = "GitHub",
	icon = "simple-icons-github",
	httpClient = httpClient,
	config = config,
	scopes = listOf("read:user", "user:email"),
	authorizeUrl = "https://github.com/login/oauth/authorize",
	tokenUrl = "https://github.com/login/oauth/access_token",
	userInfoUrl = "https://api.github.com/user",
	claims = ProviderClaimMappings(
		subject = "id",
		email = "email",
		emailVerified = null,
		name = listOf("name", "login"),
	),
) {
	override suspend fun enrichIdentity(identity: ExternalIdentity, accessToken: String): ExternalIdentity =
		resolveGitHubEmail(httpClient, identity, accessToken)

	@Single
	class Type(
		@Named(INTERNAL_HTTP_CLIENT) private val httpClient: HttpClient,
	) : LoginProviderType<GitHubLoginProviderConfig>("github", loginProviderConfig()) {
		override fun create(instanceId: String, config: GitHubLoginProviderConfig) =
			GitHubLoginProvider(instanceId, config, httpClient)
	}
}

typealias GitHubEmailsResponse = List<GitHubEmail>

@Serializable
data class GitHubEmail(
	val email: String,
	val primary: Boolean,
	val verified: Boolean,
)

private suspend fun resolveGitHubEmail(httpClient: HttpClient, identity: ExternalIdentity, accessToken: String): ExternalIdentity {
	val response = httpClient.get("https://api.github.com/user/emails") {
		bearerAuth(accessToken)
		accept(ContentType.parse("application/vnd.github+json"))
	}
	if (!response.status.isSuccess()) {
		throw LoginProviderException("Couldn't fetch GitHub emails (${response.status})")
	}

	val primary = response.body<GitHubEmailsResponse>()
		.firstOrNull { it.primary }
	return identity.copy(email = primary?.email, emailVerified = primary?.verified ?: false)
}
