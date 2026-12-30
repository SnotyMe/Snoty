package me.snoty.node.mapper

import kotlinx.serialization.Serializable
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.mapInputWithSettings
import me.snoty.extension.data.structOutput
import me.snoty.extension.schema.EmptySchema
import me.snoty.extension.schema.FieldDefaultValue
import me.snoty.extension.schema.FieldDescription
import me.snoty.extension.schema.FieldHidden
import me.snoty.extension.schema.Language
import me.snoty.node.Icon
import me.snoty.node.NodeHandleContext
import me.snoty.node.NodeHandler
import me.snoty.node.NodeSettings
import me.snoty.node.NodeWithSettings
import me.snoty.node.RegisterNode
import me.snoty.node.logger
import me.snoty.node.metadata.NodeStereotype
import me.snoty.utils.bson.encode
import org.bson.Document
import org.bson.codecs.configuration.CodecRegistry
import org.koin.core.annotation.Single
import org.koin.core.component.KoinComponent

@Serializable
data class MapperSettings(
	val engine: MapperEngine,
	@FieldDescription("The fields to map - every key will be part of the output object")
	val fields: Map<String, @Language("liquid") String>,
	@FieldDescription("If true, the ID of the input object will be preserved in the output object")
	@FieldDefaultValue("true")
	val preserveId: Boolean = true,
	@FieldDescription(
		"If true, every line of the output will be trimmed to remove surrounding non-visible characters. Useful for Liquid templates with indents.",
	)
	@FieldDefaultValue("true")
	@FieldHidden
	val trim: Boolean = false, // set to false for backwards compatibility
	@FieldHidden
	val preserveFields: List<String> = emptyList(),
) : NodeSettings

@RegisterNode(
	name = "mapper",
	displayName = "Mapper",
	icon = Icon(name = "lucide-table-dictionary"),
	stereotype = NodeStereotype.MIDDLE,
	settingsType = MapperSettings::class,
	inputType = EmptySchema::class,
	outputType = EmptySchema::class,
)
@Single
class MapperNodeHandler(
	private val codecRegistry: CodecRegistry,
) : NodeHandler, KoinComponent {
	context(ctx: NodeHandleContext)
	override suspend fun process(
		node: NodeWithSettings,
		input: NodeInput,
	) = mapInputWithSettings<Document, MapperSettings> { data, settings ->
		val mappedData = Document(
			data.mapValues { [_, value] ->
				val packageName = value?.javaClass?.packageName ?: return@mapValues null
				if (packageName.startsWith("kotlin") || packageName.startsWith("java") || value::class == Document::class) value
				else codecRegistry.encode(value)
			},
		)

		val result = settings.engine.template(logger, this@MapperNodeHandler, settings, mappedData)
		if (settings.trim) {
			result.trimAll()
		}

		structOutput(result)
	}
}
