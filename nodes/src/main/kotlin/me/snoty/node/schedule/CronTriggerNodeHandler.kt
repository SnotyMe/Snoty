package me.snoty.node.schedule

import kotlinx.serialization.Serializable
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.NodeOutput
import me.snoty.extension.scheduling.JobSchedule
import me.snoty.extension.schema.FieldDefaultValue
import me.snoty.extension.schema.Language
import me.snoty.node.*
import me.snoty.node.metadata.NodeStereotype
import org.koin.core.annotation.Single

@Serializable
data class CronTriggerNodeSettings(
	@FieldDefaultValue("0 9 * * *")
	@Language("cron")
	val expression: String,
) : NodeSettings, Schedulable {
	override fun getSchedule() = JobSchedule.Cron(expression)
}

@RegisterNode(
	name = "cron_schedule_trigger",
	displayName = "CRON Schedule Trigger",
	icon = Icon(name = "lucide-calendar-clock"),
	stereotype = NodeStereotype.TRIGGER,
	settingsType = CronTriggerNodeSettings::class,
	outputType = Unit::class,
)
@Single
class CronTriggerNodeHandler : NodeHandler {
	context(ctx: NodeHandleContext)
	override suspend fun process(node: NodeWithSettings, input: NodeInput): NodeOutput = emptyList()
}
