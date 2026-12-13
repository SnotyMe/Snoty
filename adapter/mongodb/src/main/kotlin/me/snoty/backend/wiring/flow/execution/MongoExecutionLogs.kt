package me.snoty.backend.wiring.flow.execution

import me.snoty.backend.scheduling.FlowTriggerReason
import me.snoty.backend.wiring.execution.FlowExecutionStatus
import me.snoty.backend.wiring.execution.NodeLogEntryDto
import org.bson.types.ObjectId
import kotlin.time.Instant

data class MongoExecutionLogs(
	val _id: String,
	val flowId: ObjectId,
	val triggeredBy: FlowTriggerReason?,
	val creationDate: Instant,
	val status: FlowExecutionStatus? = null,
	val logs: List<NodeLogEntryDto>,
)
