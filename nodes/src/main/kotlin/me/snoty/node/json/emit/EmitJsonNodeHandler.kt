package me.snoty.node.json.emit

import kotlinx.serialization.Serializable
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.NodeOutput
import me.snoty.extension.data.iterableStructOutput
import me.snoty.extension.schema.EmptySchema
import me.snoty.extension.schema.Language
import me.snoty.node.Icon
import me.snoty.node.NodeHandleContext
import me.snoty.node.NodeHandler
import me.snoty.node.NodeSettings
import me.snoty.node.NodeWithSettings
import me.snoty.node.RegisterNode
import me.snoty.node.getSettings
import me.snoty.node.metadata.NodeStereotype
import org.bson.Document
import org.koin.core.annotation.Single

@Serializable
data class EmitJsonSettings(
	val data: List<@Language("json") String>,
) : NodeSettings

@RegisterNode(
	name = "emitjson",
	displayName = "Emit JSON",
	icon = Icon(name = "lucide-braces"),
	settingsType = EmitJsonSettings::class,
	stereotype = NodeStereotype.START,
	outputType = EmptySchema::class,
)
@Single
class EmitJsonNodeHandler : NodeHandler {
	context(ctx: NodeHandleContext)
	override suspend fun process(node: NodeWithSettings, input: NodeInput): NodeOutput =
		iterableStructOutput(
			node.getSettings<EmitJsonSettings>()
				.data
				.map(Document::parse),
		)
}
