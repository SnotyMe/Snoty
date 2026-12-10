package me.snoty.backend.wiring.flow.execution

import me.snoty.backend.database.sql.utils.UuidTable
import me.snoty.backend.database.sql.utils.nodeId
import me.snoty.backend.database.sql.utils.utcTimestamp
import me.snoty.backend.scheduling.FlowTriggerReason
import me.snoty.backend.wiring.execution.FlowExecutionStatus
import me.snoty.backend.wiring.execution.NodeLogEntryDto
import me.snoty.backend.wiring.flow.FlowTable
import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.dao.id.IdTable
import org.koin.core.annotation.Single
import org.slf4j.event.Level

@Single(binds = [Table::class])
class FlowExecutionTable(flowTable: FlowTable) : IdTable<String>("flowexecution") {
	override val id = text("id").entityId()
	override val primaryKey = PrimaryKey(id)

	val flowId = reference("flow_id", flowTable, onDelete = ReferenceOption.CASCADE)
	val triggeredBy = enumerationByName<FlowTriggerReason>("triggered_by", 10)
	val triggeredAt = utcTimestamp("triggered_at")
	val status = enumerationByName<FlowExecutionStatus>("status", 15)
}

@Single(binds = [Table::class])
class FlowExecutionLogTable(flowExecutionTable: FlowExecutionTable) : UuidTable("flowexecutionlog") {
	val executionId = reference("execution_id", flowExecutionTable, onDelete = ReferenceOption.CASCADE)

	val timestamp = utcTimestamp("timestamp")
	val level = enumerationByName("level", 10, Level::class)
	val message = text("message")
	val node = nodeId("node").nullable()
}

fun ResultRow.toLogEntryDto(flowExecutionLogTable: FlowExecutionLogTable) = NodeLogEntryDto(
	id = this[flowExecutionLogTable.id].value.toString(),
	timestamp = this[flowExecutionLogTable.timestamp],
	level = this[flowExecutionLogTable.level],
	message = this[flowExecutionLogTable.message],
	node = this[flowExecutionLogTable.node]
)
