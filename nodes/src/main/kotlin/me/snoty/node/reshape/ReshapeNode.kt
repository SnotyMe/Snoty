package me.snoty.node.reshape

import kotlinx.serialization.Serializable
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.NodeOutput
import me.snoty.extension.data.mapInputWithSettings
import me.snoty.extension.data.structOutput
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
import me.snoty.node.logger
import me.snoty.node.metadata.NodeStereotype
import me.snoty.utils.bson.encode
import me.snoty.utils.template.liquid.LiquidTemplateParserBuilder
import org.bson.Document
import org.bson.codecs.configuration.CodecRegistry
import org.koin.core.annotation.Single
import org.koin.core.component.KoinComponent

@Serializable
data class ReshapeSettings(
	val fields: @Serializable(with = ReshapeFieldObjectSerializer::class) ReshapeField.Object = ReshapeField.Object(),

	@FieldHidden
	@FieldDefaultValue("true")
	@FieldDescription(
		"If true, every line of the output will be trimmed to remove surrounding non-visible characters. Useful for Liquid templates with indents.",
	)
	val trim: Boolean = true,

	@FieldHidden
	@FieldDefaultValue("true")
	@FieldDescription("If true, the `id` field will be preserved in the output object")
	val preserveId: Boolean = true,

	@FieldHidden
	val preserveFields: List<String> = emptyList(),
) : NodeSettings

@RegisterNode(
	name = "reshape",
	displayName = "Reshape",
	icon = Icon(name = "lucide-shuffle"),
	stereotype = NodeStereotype.MIDDLE,
	settingsType = ReshapeSettings::class,
	inputType = EmptySchema::class,
	outputType = EmptySchema::class,
)
@Single
class ReshapeNodeHandler(
	private val codecRegistry: CodecRegistry,
	private val templateParserProvider: LiquidTemplateParserBuilder,
) : NodeHandler, KoinComponent {
	context(ctx: NodeHandleContext)
	override suspend fun process(
		node: NodeWithSettings,
		input: NodeInput,
	): NodeOutput {
		val templateParser = templateParserProvider.buildLiquidTemplateParser()

		return mapInputWithSettings<Document, ReshapeSettings> { data, settings ->
			val renderContext = Document(
				data.mapValues { [_, value] ->
					val packageName = value?.javaClass?.packageName ?: return@mapValues null
					if (packageName.startsWith("kotlin") || packageName.startsWith("java") || value::class == Document::class) value
					else codecRegistry.encode(value)
				},
			)

			fun renderTemplate(template: String) =
				templateParser.parse(template)
					.render(renderContext)
					.let {
						if (settings.trim) it.trim()
						else it
					}

			fun ReshapeField.render(): Any = when (this) {
				is ReshapeField.Value -> renderTemplate(template)
				is ReshapeField.Array -> fields.map { it.field.render() }
				is ReshapeField.Object -> Document(fields.associate { it.name to it.field.render() })
			}

			val result = settings.fields.render() as Document

			if (settings.preserveId) {
				if (result["id"] == null) result["id"] = data["id"]?.toString()
			}

			settings.preserveFields.forEach {
				if (data.containsKey(it)) {
					result[it] = data[it]
				} else {
					logger.warn("Configured to preserve field '$it', but input does not contain this field")
				}
			}

			structOutput(result)
		}
	}
}
