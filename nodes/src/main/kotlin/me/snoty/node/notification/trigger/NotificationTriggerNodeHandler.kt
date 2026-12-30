package me.snoty.node.notification.trigger

import kotlinx.serialization.Serializable
import me.snoty.core.notification.NotificationId
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.NodeOutput
import me.snoty.extension.notification.NotificationAttributes
import me.snoty.extension.schema.FieldDefaultValue
import me.snoty.extension.schema.FieldDescription
import me.snoty.extension.schema.FieldHidden
import me.snoty.node.Icon
import me.snoty.node.NodeHandleContext
import me.snoty.node.NodeHandler
import me.snoty.node.NodeSettings
import me.snoty.node.NodeWithSettings
import me.snoty.node.RegisterNode
import me.snoty.node.metadata.NodeStereotype
import org.koin.core.annotation.Single
import me.snoty.extension.notification.Notification as NotificationModel

@Serializable
data class NotificationTriggerNodeSettings(
	@FieldDefaultValue("false")
	@FieldDescription("Receive Notifications from all Flows, not just this one")
	val global: Boolean = false,
	@FieldHidden
	@FieldDefaultValue("true")
	@FieldDescription("Only trigger if the Notification is new")
	val onlyNew: Boolean = true,
) : NodeSettings

data class Notification(
	val id: NotificationId,
	val attributes: NotificationAttributes,
	val title: String,
	val description: String?,
	val count: Int,
)

fun NotificationModel.toDto(): Notification = Notification(
	id = id,
	attributes = attributes,
	title = title,
	description = description,
	count = count,
)

@RegisterNode(
	displayName = "Notification Trigger",
	name = "notification_trigger",
	icon = Icon(name = "lucide-bell"),
	stereotype = NodeStereotype.TRIGGER,
	settingsType = NotificationTriggerNodeSettings::class,
	outputType = Notification::class,
)
@Single
class NotificationTriggerNodeHandler : NodeHandler {
	context(ctx: NodeHandleContext)
	override suspend fun process(
		node: NodeWithSettings,
		input: NodeInput,
	): NodeOutput = input
}
