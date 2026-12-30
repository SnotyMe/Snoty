package me.snoty.node.calendar

import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.server.response.respondOutputStream
import kotlinx.serialization.Serializable
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.NodeOutput
import me.snoty.extension.data.get
import me.snoty.extension.error.ForbiddenException
import me.snoty.extension.schema.FieldCensored
import me.snoty.extension.schema.FieldDescription
import me.snoty.node.Icon
import me.snoty.node.NodeHandleContext
import me.snoty.node.NodeHandler
import me.snoty.node.NodeSettings
import me.snoty.node.NodeWithSettings
import me.snoty.node.RegisterNode
import me.snoty.node.getSettings
import me.snoty.node.logger
import me.snoty.node.metadata.NodeStereotype
import me.snoty.node.persistence.NodePersistenceFactory
import me.snoty.node.persistence.invoke
import me.snoty.node.routing.NodeRouteFactory
import me.snoty.utils.filterNot
import me.snoty.utils.http.respondStatus
import net.fortuna.ical4j.data.CalendarOutputter
import org.koin.core.annotation.Single
import java.nio.charset.StandardCharsets

@Serializable
data class ICalSettings(
	@FieldDescription("A secret that has to be provided to access the calendar")
	@FieldCensored
	val secret: String? = null,
) : NodeSettings

@RegisterNode(
	name = "ical",
	displayName = "ICal",
	icon = Icon(name = "lucide-calendar-days"),
	stereotype = NodeStereotype.END,
	settingsType = ICalSettings::class,
	inputType = CalendarEvent::class,
)
@Single
class ICalNodeHandler(
	persistenceFactory: NodePersistenceFactory,
	nodeRouteFactory: NodeRouteFactory,
	iCalBuilder: ICalBuilder,
) : NodeHandler {
	private val eventPersistenceService = persistenceFactory<CalendarEvent>("events")

	init {
		nodeRouteFactory("calendar.ics", HttpMethod.Get, verifyUser = false) { node ->
			val settings = node.getSettings<ICalSettings>()
			val secret = settings.secret
			if (!secret.isNullOrEmpty() && secret != call.queryParameters["secret"]) {
				call.respondStatus(ForbiddenException("Invalid calendar secret"))
				return@nodeRouteFactory
			}

			val events = eventPersistenceService.getEntities(node)

			val calendar = iCalBuilder.build(node.id.value, node.name, events)

			val contentType = calendar.getContentType(StandardCharsets.UTF_8)
			val outputter = CalendarOutputter()
			call.respondOutputStream(ContentType.parse(contentType)) {
				outputter.output(calendar, this)
			}
		}
	}

	context(ctx: NodeHandleContext)
	override suspend fun process(node: NodeWithSettings, input: NodeInput): NodeOutput {
		val events = input
			.map { it.get<CalendarEvent>() }
			.filterNot(
				predicate = { it.date == null && (it.startDate == null || it.endDate == null) },
				ifTrue = { logger.error("Event has no date or start/end date") },
			)
		eventPersistenceService.setEntities(node, events) { it.id }

		return emptyList()
	}
}
