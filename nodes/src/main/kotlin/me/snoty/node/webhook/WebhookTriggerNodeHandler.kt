package me.snoty.node.webhook

import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receiveText
import io.ktor.server.response.respond
import kotlinx.serialization.Serializable
import me.snoty.extension.data.IntermediateDataMapperRegistry
import me.snoty.extension.data.NodeInput
import me.snoty.extension.error.ForbiddenException
import me.snoty.extension.scheduling.NodeScheduler
import me.snoty.extension.schema.EmptySchema
import me.snoty.extension.schema.FieldCensored
import me.snoty.extension.schema.FieldDescription
import me.snoty.node.Icon
import me.snoty.node.NodeHandleContext
import me.snoty.node.NodeHandler
import me.snoty.node.NodeSettings
import me.snoty.node.NodeWithSettings
import me.snoty.node.RegisterNode
import me.snoty.node.getSettings
import me.snoty.node.metadata.NodeStereotype
import me.snoty.node.routing.NodeRouteFactory
import me.snoty.utils.ParseFormat
import me.snoty.utils.TextParser
import me.snoty.utils.http.respondStatus
import org.bson.Document
import org.koin.core.annotation.Single
import org.slf4j.event.Level

@Serializable
data class WebhookTriggerNodeSettings(
	@FieldDescription("Optional Secret to verify the webhook request")
	@FieldCensored
	val secret: String? = null,
	val serializeAs: ParseFormat,
) : NodeSettings

data class WebhookTriggerNodeOutput(
	val payload: EmptySchema,
)

@RegisterNode(
	name = "webhook_trigger",
	displayName = "Webhook Trigger",
	icon = Icon(name = "lucide-webhook"),
	stereotype = NodeStereotype.TRIGGER,
	settingsType = WebhookTriggerNodeSettings::class,
	outputType = WebhookTriggerNodeOutput::class,
)
@Single
class WebhookTriggerNodeHandler(
	nodeRouteFactory: NodeRouteFactory,
	textParser: TextParser,
	intermediateDataMapperRegistry: IntermediateDataMapperRegistry,
	nodeScheduler: NodeScheduler,
) : NodeHandler {
	init {
		nodeRouteFactory("webhook", HttpMethod.Post, verifyUser = false) { node ->
			val settings = node.getSettings<WebhookTriggerNodeSettings>()
			val secret = settings.secret
			if (!secret.isNullOrEmpty() && secret != call.queryParameters["secret"]) {
				call.respondStatus(ForbiddenException("Invalid webhook secret"))
				return@nodeRouteFactory
			}

			val payloadText = call.receiveText()
			val payload = textParser.parse(settings.serializeAs, payloadText)

			val inputDocument = Document(WebhookTriggerNodeOutput::payload.name, payload)
			val mapper = intermediateDataMapperRegistry.getFirstCompatibleMapper(inputDocument::class)
			val input = mapper.serialize(inputDocument)

			nodeScheduler.trigger(node, logLevel = Level.INFO, listOf(input))

			call.respond(HttpStatusCode.Accepted)
		}
	}

	context(ctx: NodeHandleContext)
	override suspend fun process(
		node: NodeWithSettings,
		input: NodeInput,
	) = input
}
