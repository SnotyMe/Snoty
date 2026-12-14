package me.snoty.backend.wiring.flow.execution

import me.snoty.backend.database.sql.utils.utcTimestamp
import me.snoty.backend.scheduling.FlowTriggerReason
import me.snoty.backend.wiring.execution.FlowExecutionStatus
import me.snoty.backend.wiring.flow.FlowTable
import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.dao.id.IdTable
import org.koin.core.annotation.Single

@Single(binds = [Table::class])
class FlowExecutionTable(flowTable: FlowTable) : IdTable<String>("flowexecution") {
	override val id = text("id").entityId()
	override val primaryKey = PrimaryKey(id)

	val flowId = reference("flow_id", flowTable, onDelete = ReferenceOption.CASCADE)
	val triggeredBy = enumerationByName<FlowTriggerReason>("triggered_by", 10)
	val triggeredAt = utcTimestamp("triggered_at")
	val status = enumerationByName<FlowExecutionStatus>("status", 15)
}
