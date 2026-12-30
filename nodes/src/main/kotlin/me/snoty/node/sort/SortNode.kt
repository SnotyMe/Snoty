package me.snoty.node.sort

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import me.snoty.extension.data.IntermediateData
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.NodeOutput
import me.snoty.extension.data.get
import me.snoty.extension.error.fail
import me.snoty.extension.notification.NotificationAttribute
import me.snoty.extension.schema.DisplayName
import me.snoty.extension.schema.EmptySchema
import me.snoty.extension.schema.FieldDefaultValue
import me.snoty.extension.schema.FieldDescription
import me.snoty.extension.schema.Language
import me.snoty.node.Icon
import me.snoty.node.NodeHandleContext
import me.snoty.node.NodeHandler
import me.snoty.node.NodeSettings
import me.snoty.node.NodeWithSettings
import me.snoty.node.RegisterNode
import me.snoty.node.getSettings
import me.snoty.node.metadata.NodeStereotype
import me.snoty.utils.bson.getByPath
import me.snoty.utils.template.liquid.LiquidTemplateParserBuilder
import org.bson.Document
import org.koin.core.annotation.Single

@Serializable
data class SortSettings(
	val sort: Sort = Sort.Field("key"),
) : NodeSettings

@Serializable
sealed interface Sort {
	enum class Order {
		@DisplayName("Ascending")
		ASC,

		@DisplayName("Descending")
		DESC,
	}

	@Serializable
	@SerialName("Field")
	data class Field(val field: String, @FieldDefaultValue("ASC") val order: Order = Order.ASC) : Sort

	@Serializable
	@SerialName("By")
	data class By(@Language("liquid") val lookup: String, @FieldDefaultValue("ASC") val order: Order = Order.ASC) : Sort

	@Serializable
	@SerialName("Comparator")
	data class Comparator(
		@Language("liquid") @FieldDescription("A numeric value returning the distance between a and b") val expression: String,
	) : Sort
}

@RegisterNode(
	name = "sort",
	displayName = "Sort",
	icon = Icon(name = "lucide-arrow-down-wide-narrow"),
	stereotype = NodeStereotype.MIDDLE,
	inputType = EmptySchema::class,
	settingsType = SortSettings::class,
	outputType = EmptySchema::class,
)
@Single
class SortNodeHandler(
	private val templateParserProvider: LiquidTemplateParserBuilder,
) : NodeHandler {
	context(ctx: NodeHandleContext)
	override suspend fun process(node: NodeWithSettings, input: NodeInput): NodeOutput {
		val settings: SortSettings = node.getSettings()

		val documents = input.map { it to it.get<Document>() }

		val templateParser by lazy {
			templateParserProvider.buildLiquidTemplateParser()
		}

		return when (val sort = settings.sort) {
			is Sort.Field -> {
				val selector: (Pair<IntermediateData, Document>) -> Comparable<*> = { [_, doc] ->
					val comparable = (doc.getByPath(sort.field) as? Comparable<*>)
						?: fail("Cannot sort by non-comparable value")
					when (comparable) {
						is String -> comparable.lowercase() // users probably expect case-insensitive sorting
						is Number -> comparable.toDouble() // normalize to prevent different number types clashing
						else -> comparable
					}
				}

				documents.sortedWith(
					when (sort.order) {
						Sort.Order.ASC -> compareBy(selector)
						Sort.Order.DESC -> compareByDescending(selector)
					},
				)
			}

			is Sort.By -> {
				val parsed = templateParser.parse(sort.lookup)

				val byKey = compareBy<String>(
					{ it.toDoubleOrNull() },
					{ it.lowercase() },
				)
				val comparator = if (sort.order == Sort.Order.ASC) byKey else byKey.reversed()

				documents
					.map { it to parsed.render(it.second).trim() }
					.sortedWith(compareBy(comparator) { it.second })
					.map { it.first }
			}

			is Sort.Comparator -> {
				val parsed = templateParser.parse(sort.expression)
				documents.sortedWith { [_, a], [_, b] ->
					val data = mapOf(
						"a" to a,
						"b" to b,
					)
					val output = parsed.render(data).trim()
					output.toIntOrNull() ?: fail(
						"Invalid sort value",
						"Expected integer value",
						attributes = mapOf(
							NotificationAttribute.DEBUG_DETAILS_CONTENT.key to output,
						),
					)
				}
			}
		}.map { it.first }
	}
}
