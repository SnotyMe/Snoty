package me.snoty.node.schedule

import kotlinx.serialization.Serializable
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.NodeOutput
import me.snoty.extension.scheduling.JobSchedule
import me.snoty.extension.schema.DurationLimits
import me.snoty.extension.schema.FieldDefaultValue
import me.snoty.node.*
import me.snoty.node.metadata.NodeStereotype
import org.koin.core.annotation.Single
import kotlin.time.Duration

@Serializable
data class RecurringTriggerNodeSettings(
	@FieldDefaultValue("PT15M")
	@DurationLimits(min = MIN, max = MAX)
	val interval: Duration,
) : NodeSettings, Schedulable {

	companion object {
		const val MIN = "PT5M"
		val MIN_DURATION = Duration.parse(MIN)
		const val MAX = "P30D"
		val MAX_DURATION = Duration.parse(MAX)
	}

	init {
		require(interval >= MIN_DURATION) {
			"Schedule must be at least $MIN_DURATION"
		}
		require(interval <= MAX_DURATION) {
			"Schedule must be at most $MAX_DURATION"
		}
	}

	override fun getSchedule() = JobSchedule.Recurring(interval)
}

@RegisterNode(
	name = "recurring_schedule_trigger",
	displayName = "Recurring Schedule Trigger",
	icon = Icon(name = "lucide-clock"),
	stereotype = NodeStereotype.TRIGGER,
	settingsType = RecurringTriggerNodeSettings::class,
	outputType = Unit::class,
)
@Single
class RecurringTriggerNodeHandler : NodeHandler {
	context(ctx: NodeHandleContext)
	override suspend fun process(node: NodeWithSettings, input: NodeInput): NodeOutput = emptyList()
}
