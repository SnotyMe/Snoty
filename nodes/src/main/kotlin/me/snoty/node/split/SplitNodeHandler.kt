package me.snoty.node.split

import kotlinx.serialization.Serializable
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.NodeOutput
import me.snoty.extension.data.mapInputWithSettings
import me.snoty.extension.data.serializeBson
import me.snoty.extension.data.serializePolymorphic
import me.snoty.extension.error.fail
import me.snoty.extension.schema.EmptySchema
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
import me.snoty.utils.bson.getByPath
import me.snoty.utils.bson.setByPath
import org.bson.Document
import org.koin.core.annotation.Single

@Serializable
data class SplitSettings(
	@FieldDescription(
		"The key on which to split the input data. Other elements will be shared between the individual outputs.",
	)
	val key: String,
	@FieldDescription("If false, the Node will throw an error instead of looping through object values.")
	@FieldDefaultValue("true")
	val loopThroughObjectKeys: Boolean = true,
	@FieldHidden
	@FieldDefaultValue("REPLACE_ROOT")
	val behavior: SplitBehavior = SplitBehavior.REPLACE_ROOT,
	@FieldHidden
	@FieldDescription("If true, inputs with the key missing will emit empty output rather than failing.")
	val ignoreMissingKey: Boolean = false,
) : NodeSettings

enum class SplitBehavior {
	@FieldDescription("Creates a new output object only consisting of the list item.")
	REPLACE_ROOT,

	@FieldDescription("Replaces the specified key with the list item, keeping other elements in the output object.")
	REPLACE_KEY,
}

@RegisterNode(
	name = "split",
	displayName = "Split",
	icon = Icon(name = "lucide-split"),
	inputType = EmptySchema::class,
	outputType = EmptySchema::class,
	settingsType = SplitSettings::class,
	stereotype = NodeStereotype.MIDDLE,
)
@Single
class SplitNodeHandler : NodeHandler {
	context(ctx: NodeHandleContext)
	override suspend fun process(
		node: NodeWithSettings,
		input: NodeInput,
	): NodeOutput = mapInputWithSettings<Document, SplitSettings> { data, settings ->
		val key = settings.key
		val splitData = data.getByPath(key)
			?: if (settings.ignoreMissingKey) return@mapInputWithSettings emptyList()
			else fail("Split key '$key' not found in input data")

		val list = when (splitData) {
			is List<*> -> splitData.filterNotNull()
			is Document if settings.loopThroughObjectKeys -> splitData.values
			else -> fail("Data at key '$key' must be a list or loopThroughObjectKeys must be true")
		}

		list.map { item ->
			when (settings.behavior) {
				SplitBehavior.REPLACE_ROOT -> serializePolymorphic(item)

				SplitBehavior.REPLACE_KEY -> {
					val document = Document(data)
					document.setByPath(key, item)
					serializeBson(document)
				}
			}
		}
	}
}
