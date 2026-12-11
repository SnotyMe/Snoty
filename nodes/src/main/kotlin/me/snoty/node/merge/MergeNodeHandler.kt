package me.snoty.node.merge

import kotlinx.serialization.Serializable
import me.snoty.backend.schema.EmptySchema
import me.snoty.backend.schema.FieldDefaultValue
import me.snoty.backend.schema.FieldDescription
import me.snoty.backend.wiring.data.*
import me.snoty.backend.wiring.node.*
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.NodeOutput
import me.snoty.extension.data.get
import me.snoty.extension.data.iterableStructOutput
import me.snoty.node.metadata.NodeStereotype
import me.snoty.node.NodeWithSettings
import me.snoty.node.getConfig
import me.snoty.node.Icon
import me.snoty.node.NodeHandleContext
import me.snoty.node.NodeHandler
import me.snoty.node.NodeSettings
import me.snoty.node.RegisterNode
import org.bson.Document
import org.koin.core.annotation.Single

@Serializable
data class MergeSettings(
	@FieldDescription("The key under which to save the input data.")
	@FieldDefaultValue("elements")
	val key: String = "elements",
	@FieldDescription("Number of entries per output")
	val batchSize: Int? = null,
) : NodeSettings

@RegisterNode(
	name = "merge",
	displayName = "Merge",
	icon = Icon(name = "lucide-merge"),
	inputType = EmptySchema::class,
	outputType = EmptySchema::class,
	settingsType = MergeSettings::class,
	stereotype = NodeStereotype.MIDDLE,
)
@Single
class MergeNodeHandler : NodeHandler {
	context(_: NodeHandleContext)
	override suspend fun process(
		node: NodeWithSettings,
		input: NodeInput
	): NodeOutput {
		val settings = node.getConfig<MergeSettings>()

		val merged = input
			.chunked(settings.batchSize ?: Int.MAX_VALUE)
			.map { chunk ->
				val value = chunk.map { it.get<Document>() }
				Document(settings.key, value)
			}

		return iterableStructOutput(merged)
	}
}
