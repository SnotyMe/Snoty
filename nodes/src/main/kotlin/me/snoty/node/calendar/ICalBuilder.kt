package me.snoty.node.calendar

import kotlinx.coroutines.flow.Flow
import net.fortuna.ical4j.model.Calendar
import net.fortuna.ical4j.model.component.VEvent
import net.fortuna.ical4j.model.property.*
import net.fortuna.ical4j.model.property.immutable.ImmutableVersion
import org.koin.core.annotation.Single
import kotlin.time.toJavaInstant

@Single
class ICalBuilder(private val config: ICalConfig) {
	suspend fun build(calendarId: String, name: String, events: Flow<CalendarEvent>): Calendar {
		val calendar = Calendar()
		calendar.add<Calendar>(ProdId("-//Snoty//Snoty Calendar @ ${config.domain}//EN"))
		calendar.add<Calendar>(Name(name))
		calendar.add<Calendar>(Uid("${calendarId}@${config.domain}"))
		calendar.add<Calendar>(ImmutableVersion.VERSION_2_0)

		events.collect { row ->
			calendar.add<Calendar>(
				VEvent().apply {
					add<VEvent>(Uid("${row.id}-${calendarId}@${config.domain}"))
					add<VEvent>(Summary(row.name))

					(row.startDate ?: row.date)?.toJavaInstant()?.let { add<VEvent>(DtStart(it)) }
					(row.endDate ?: row.date)?.toJavaInstant()?.let { add<VEvent>(DtEnd(it)) }

					row.description?.takeIf { it.isNotEmpty() }?.let { add<VEvent>(Description(it)) }
					row.location?.takeIf { it.isNotEmpty() }?.let { add<VEvent>(Location(it)) }
				}
			)
		}

		return calendar
	}
}
