package me.snoty.node.filter

import kotlinx.serialization.Serializable
import liqp.TemplateParser
import me.snoty.backend.schema.FieldDescription
import me.snoty.backend.schema.Language
import me.snoty.backend.utils.bson.encodeObjects
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.NodeOutput
import me.snoty.backend.wiring.node.*
import me.snoty.node.metadata.NodeStereotype
import me.snoty.node.NodeWithSettings
import me.snoty.node.getConfig
import me.snoty.node.Icon
import me.snoty.node.NodeHandleContext
import me.snoty.node.NodeHandler
import me.snoty.node.NodeSettings
import me.snoty.node.RegisterNode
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
	context(_: NodeHandleContext)
	override suspend fun process(node: NodeWithSettings, input: NodeInput): NodeOutput {
		val settings: FilterSettings = node.getConfig()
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
