package me.snoty.node.discord

import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable
import me.snoty.extension.credential.Credential
import me.snoty.extension.credential.CredentialRef
import me.snoty.extension.credential.RegisterCredential
import me.snoty.extension.credential.resolve
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.eachInputWithSettings
import me.snoty.extension.schema.FieldCensored
import me.snoty.extension.schema.FieldDescription
import me.snoty.extension.schema.FieldName
import me.snoty.node.Icon
import me.snoty.node.NodeHandleContext
import me.snoty.node.NodeHandler
import me.snoty.node.NodeSettings
import me.snoty.node.NodeWithSettings
import me.snoty.node.RegisterNode
import me.snoty.node.logger
import me.snoty.node.metadata.NodeStereotype
import org.koin.core.annotation.Single

@Serializable
@RegisterCredential("DiscordWebhook")
data class DiscordWebhookCredential(
	@FieldName("Webhook URL")
	@FieldCensored
	val webhookUrl: String,
) : Credential()

@Serializable
data class DiscordSettings(
	val credentials: CredentialRef<DiscordWebhookCredential>? = null,
	@FieldName("Empty is Error")
	@FieldDescription("If enabled, no message content will result in an error")
	val emptyIsError: Boolean = true,
) : NodeSettings

@RegisterNode(
	name = "discord",
	displayName = "Discord",
	icon = Icon(name = "logos-discord-icon"),
	stereotype = NodeStereotype.END,
	settingsType = DiscordSettings::class,
	inputType = DiscordWebhook.Message::class,
)
@Single
class DiscordNodeHandler(
	private val client: HttpClient,
) : NodeHandler {
	context(ctx: NodeHandleContext)
	override suspend fun process(
		node: NodeWithSettings,
		input: NodeInput,
	) = eachInputWithSettings<DiscordWebhook.Message, DiscordSettings> { data, settings ->
		if (data.content.isNullOrEmpty() && data.embeds.isEmpty()) {
			if (settings.emptyIsError) {
				throw IllegalStateException("Discord message content and fields are empty")
			} else {
				logger.warn("Discord message content is empty, aborting...")
				return@eachInputWithSettings
			}
		}

		logger.info("Sending message {} to Discord webhook...", data)

		val credentials = settings.credentials.resolve()
		client.post(credentials.webhookUrl) {
			contentType(ContentType.Application.Json)
			setBody(data)
		}
	}
}
