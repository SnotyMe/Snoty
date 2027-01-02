package me.snoty.node.limit

import kotlinx.serialization.Serializable
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.NodeOutput
import me.snoty.extension.schema.EmptySchema
import me.snoty.extension.schema.FieldDefaultValue
import me.snoty.extension.schema.FieldDescription
import me.snoty.extension.schema.NumberRange
import me.snoty.node.NodeHandleContext
import me.snoty.node.NodeHandler
import me.snoty.node.NodeSettings
import me.snoty.node.NodeWithSettings
import me.snoty.node.RegisterNode
import me.snoty.node.getSettings
import me.snoty.node.metadata.NodeStereotype
import org.koin.core.annotation.Single

@Serializable
data class LimitSettings(
	@FieldDescription("The maximum number of items to forward.")
	@FieldDefaultValue("10")
	@NumberRange(min = 0.0, max = Int.MAX_VALUE.toDouble())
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
	context(ctx: NodeHandleContext)
	override suspend fun process(node: NodeWithSettings, input: NodeInput): NodeOutput {
		val settings = node.getSettings<LimitSettings>()
		return input.take(settings.count)
	}
}
