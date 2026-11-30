package me.snoty.backend.authentication.local.provider.stereotype

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.client.request.forms.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import me.snoty.backend.authentication.local.provider.*

open class GenericOAuth2LoginProvider(
	override val id: String,
	override val displayName: String,
	override val icon: String?,
	private val httpClient: HttpClient,
	private val config: OAuthClientConfig,
	private val scopes: List<String>,
	private val authorizeUrl: String,
	private val tokenUrl: String,
	private val userInfoUrl: String,
	private val claims: ProviderClaimMappings,
) : LoginProvider {
	override fun authorizationUrl(): String = URLBuilder(authorizeUrl).apply {
		parameters.append("client_id", config.clientId)
		parameters.append("response_type", "code")
		if (scopes.isNotEmpty()) parameters.append("scope", scopes.joinToString(" "))
	}.buildString()

	override suspend fun exchange(code: String, redirectUrl: String): ExternalIdentity {
		val token = httpClient.exchangeCode(tokenUrl, code, redirectUrl, config.clientId, config.clientSecret)
		val accessToken = token.accessToken
			?: throw LoginProviderException("Provider $id returned no access token")

		val identity = httpClient.fetchJsonObject(userInfoUrl, accessToken)
			.toIdentity(id, claims)

		return enrichIdentity(identity, accessToken)
	}

	open suspend fun enrichIdentity(identity: ExternalIdentity, accessToken: String): ExternalIdentity = identity
}

@Serializable
private data class OAuthTokenResponse(
	@SerialName("access_token") val accessToken: String? = null,
	@SerialName("token_type") val tokenType: String? = null,
	@SerialName("id_token") val idToken: String? = null,
	@SerialName("scope") val scope: String? = null,
	@SerialName("expires_in") val expiresIn: Long? = null,
	@SerialName("error") val error: String? = null,
	@SerialName("error_description") val errorDescription: String? = null,
)

private suspend fun HttpClient.exchangeCode(
	tokenUrl: String,
	code: String,
	redirectUri: String,
	clientId: String,
	clientSecret: String,
): OAuthTokenResponse {
	val response = submitForm(
		url = tokenUrl,
		formParameters = parameters {
			append("grant_type", "authorization_code")
			append("code", code)
			append("redirect_uri", redirectUri)
			append("client_id", clientId)
			append("client_secret", clientSecret)
		},
	) {
		accept(ContentType.Application.Json)
	}

	val body = runCatching { response.body<OAuthTokenResponse>() }.getOrNull()
	if (!response.status.isSuccess() || body == null || body.error != null) {
		val reason = body?.let { it.errorDescription ?: it.error } ?: response.bodyAsText().take(200)
		throw LoginProviderException("Token exchange failed (${response.status}): $reason")
	}

	return body
}
