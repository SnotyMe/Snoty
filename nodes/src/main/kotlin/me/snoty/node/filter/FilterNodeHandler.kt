package me.snoty.node.filter

import kotlinx.serialization.Serializable
import liqp.TemplateParser
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.NodeOutput
import me.snoty.extension.data.get
import me.snoty.extension.schema.FieldDescription
import me.snoty.extension.schema.Language
import me.snoty.node.*
import me.snoty.node.metadata.NodeStereotype
import me.snoty.utils.bson.encodeObjects
import org.bson.Document
import org.bson.codecs.configuration.CodecRegistry
import org.koin.core.annotation.Single

@Serializable
data class FilterSettings(
	@Language("liquid")
	@FieldDescription("Liquid template returning `true` (keep element) or `false` (drop element)")
	val expression: String,
) : NodeSettings

@RegisterNode(
	name = "filter",
	displayName = "Filter",
	icon = Icon(name = "lucide-funnel"),
	settingsType = FilterSettings::class,
	stereotype = NodeStereotype.MIDDLE,
	inputType = Any::class,
	outputType = Any::class,
)
@Single
class FilterNodeHandler(
	private val codecRegistry: CodecRegistry,
) : NodeHandler {
	context(ctx: NodeHandleContext)
	override suspend fun process(node: NodeWithSettings, input: NodeInput): NodeOutput {
		val settings: FilterSettings = node.getSettings()
		val template = TemplateParser.DEFAULT.parse(settings.expression)
		
		// no modifications happen to the original data
		val result = input.filter {
			val data = it.get<Document>().encodeObjects(codecRegistry)
			val rendered = template.render(data).trim()
			rendered.trim().toBooleanStrict()
		}
		
		return result
	}
}
