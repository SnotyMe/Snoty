package me.snoty.node.limit

import kotlinx.serialization.Serializable
import me.snoty.backend.schema.EmptySchema
import me.snoty.backend.schema.FieldDefaultValue
import me.snoty.backend.schema.FieldDescription
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.NodeOutput
import me.snoty.node.NodeHandleContext
import me.snoty.node.NodeHandler
import me.snoty.node.NodeSettings
import me.snoty.node.RegisterNode
import me.snoty.node.metadata.NodeStereotype
import me.snoty.node.NodeWithSettings
import me.snoty.node.getConfig
import org.koin.core.annotation.Single

@Serializable
data class LimitSettings(
	@FieldDescription("The maximum number of items to forward.")
	@FieldDefaultValue("10")
	val count: Int = 10,
) : NodeSettings

@RegisterNode(
	name = "limit",
	displayName = "Limit",
	inputType = EmptySchema::class,
	outputType = EmptySchema::class,
	settingsType = LimitSettings::class,
	stereotype = NodeStereotype.MIDDLE,
)
@Single
class LimitNode : NodeHandler {
	context(_: NodeHandleContext)
	override suspend fun process(node: NodeWithSettings, input: NodeInput): NodeOutput {
		val settings = node.getConfig<LimitSettings>()
		return input.take(settings.count)
	}
}
