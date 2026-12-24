package me.snoty.node.json.emit

import kotlinx.serialization.Serializable
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.NodeOutput
import me.snoty.extension.data.iterableStructOutput
import me.snoty.extension.schema.EmptySchema
import me.snoty.extension.schema.Language
import me.snoty.node.*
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
			.map(Document::parse)
		)
}
