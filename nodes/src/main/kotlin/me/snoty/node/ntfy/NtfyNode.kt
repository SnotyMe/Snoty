package me.snoty.node.ntfy

import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.Url
import io.ktor.http.contentType
import kotlinx.serialization.Serializable
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.NodeOutput
import me.snoty.extension.data.eachInputWithSettings
import me.snoty.extension.error.fail
import me.snoty.extension.schema.FieldDescription
import me.snoty.extension.schema.NoSchema
import me.snoty.node.Icon
import me.snoty.node.NodeHandleContext
import me.snoty.node.NodeHandler
import me.snoty.node.NodeSettings
import me.snoty.node.NodeWithSettings
import me.snoty.node.RegisterNode
import me.snoty.node.metadata.NodeStereotype
import me.snoty.utils.orNull
import org.koin.core.annotation.Single

@Serializable
data class NtfySettings(
	@FieldDescription("The topic to use if none is provided in the Node input")
	val defaultTopic: String? = null,

	val server: String? = null,
) : NodeSettings

@RegisterNode(
	name = "ntfy",
	displayName = "Ntfy",
	icon = Icon(name = "selfhst-ntfy"),
	stereotype = NodeStereotype.END,
	settingsType = NtfySettings::class,
	inputType = NtfyInput::class,
	outputType = NoSchema::class,
)
@Single
class NtfyNodeHandler(
	private val httpClient: HttpClient,
) : NodeHandler {
	context(ctx: NodeHandleContext)
	override suspend fun process(
		node: NodeWithSettings,
		input: NodeInput,
	): NodeOutput = eachInputWithSettings<NtfyInput, NtfySettings> { input, settings ->
		val url = Url(settings.server.orNull() ?: "https://ntfy.sh")
		val combinedInput = input.copy(
			topic = input.topic.orNull() ?: settings.defaultTopic.orNull() ?: fail("No Ntfy topic provided"),
		)
		httpClient.post(url) {
			contentType(ContentType.Application.Json)
			setBody(combinedInput)
		}
	}
}
