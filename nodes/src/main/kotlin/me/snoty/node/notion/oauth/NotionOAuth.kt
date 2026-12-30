package me.snoty.node.notion.oauth

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.basicAuth
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import me.snoty.core.node.NodeType
import me.snoty.extension.config.Config
import me.snoty.node.notion.NOTION_BASE_URL
import me.snoty.node.notion.NotionConfig
import me.snoty.node.routing.buildHandlerNodeApiUrl
import org.koin.core.annotation.Factory

interface NotionOAuth {
	val redirectUri: String

	suspend fun exchangeToken(code: String): String
}

@Factory
class NotionOAuthImpl(
	private val httpClient: HttpClient,
	private val notionConfig: NotionConfig,
	config: Config,
	type: NodeType,
) : NotionOAuth {
	override val redirectUri = buildHandlerNodeApiUrl(config, type, "callback")

	@Serializable
	data class NotionTokenResponse(@SerialName("access_token") val accessToken: String)

	@Serializable
	data class TokenRequest(
		@SerialName("grant_type") val grantType: String = "authorization_code",
		val code: String,
		@SerialName("redirect_uri") val redirectUri: String,
	)

	override suspend fun exchangeToken(code: String) = httpClient.post("$NOTION_BASE_URL/oauth/token") {
		basicAuth(username = notionConfig.clientId, password = notionConfig.clientSecret)
		contentType(ContentType.Application.Json)
		setBody(
			TokenRequest(
				code = code,
				redirectUri = redirectUri,
			),
		)
	}.body<NotionTokenResponse>().accessToken
}
