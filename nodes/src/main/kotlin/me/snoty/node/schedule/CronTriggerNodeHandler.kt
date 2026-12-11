package me.snoty.node.schedule

import kotlinx.serialization.Serializable
import me.snoty.backend.scheduling.JobSchedule
import me.snoty.backend.scheduling.Schedulable
import me.snoty.backend.schema.FieldDefaultValue
import me.snoty.backend.schema.Language
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.NodeOutput
import me.snoty.backend.wiring.node.*
import me.snoty.node.metadata.NodeStereotype
import me.snoty.node.NodeWithSettings
import me.snoty.node.Icon
import me.snoty.node.NodeHandleContext
import me.snoty.node.NodeHandler
import me.snoty.node.NodeSettings
import me.snoty.node.RegisterNode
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
	context(_: NodeHandleContext)
	override suspend fun process(node: NodeWithSettings, input: NodeInput): NodeOutput = emptyList()
}
