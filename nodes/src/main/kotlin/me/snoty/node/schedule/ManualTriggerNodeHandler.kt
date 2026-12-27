package me.snoty.node.schedule

import kotlinx.serialization.Serializable
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.NodeOutput
import me.snoty.node.metadata.NodeStereotype
import me.snoty.node.NodeWithSettings
import me.snoty.node.Icon
import me.snoty.node.NodeHandleContext
import me.snoty.node.NodeHandler
import me.snoty.node.NodeSettings
import me.snoty.node.RegisterNode
import org.koin.core.annotation.Single

@Serializable
class ManualTriggerNodeSettings : NodeSettings

@RegisterNode(
	name = "manual_trigger",
	displayName = "Manual Trigger",
	icon = Icon(name = "lucide-play"),
	stereotype = NodeStereotype.TRIGGER,
	settingsType = ManualTriggerNodeSettings::class,
	outputType = Unit::class,
)
@Single
class ManualTriggerNodeHandler : NodeHandler {
	context(ctx: NodeHandleContext)
	override suspend fun process(node: NodeWithSettings, input: NodeInput): NodeOutput = emptyList()
}
