package me.snoty.node.ntfy

import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.http.*
import kotlinx.serialization.Serializable
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.NodeOutput
import me.snoty.extension.data.eachWithSettings
import me.snoty.extension.error.fail
import me.snoty.extension.schema.FieldDescription
import me.snoty.extension.schema.NoSchema
import me.snoty.node.*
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
	outputType = NoSchema::class
)
@Single
class NtfyNodeHandler(
	private val httpClient: HttpClient,
) : NodeHandler {
	context(_: NodeHandleContext)
	override suspend fun process(
		node: NodeWithSettings,
		input: NodeInput,
	): NodeOutput = eachWithSettings<NtfyInput, NtfySettings>(input, node) { input, settings ->
		val url = Url(settings.server.orNull() ?: "https://ntfy.sh")
		val combinedInput = input.copy(
			topic = input.topic.orNull() ?: settings.defaultTopic.orNull() ?: fail("No Ntfy topic provided")
		)
		httpClient.post(url) {
			contentType(ContentType.Application.Json)
			setBody(combinedInput)
		}
	}
}
