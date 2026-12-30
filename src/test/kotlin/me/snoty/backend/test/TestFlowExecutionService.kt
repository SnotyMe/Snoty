package me.snoty.backend.test

import kotlinx.coroutines.flow.Flow
import me.snoty.backend.scheduling.FlowTriggerReason
import me.snoty.backend.wiring.execution.EnumeratedFlowExecution
import me.snoty.backend.wiring.execution.FlowExecution
import me.snoty.backend.wiring.execution.FlowExecutionStatus
import me.snoty.backend.wiring.execution.NodeDataEntry
import me.snoty.backend.wiring.execution.NodeDataEntryDto
import me.snoty.backend.wiring.execution.NodeLogEntry
import me.snoty.backend.wiring.execution.NodeLogEntryDto
import me.snoty.backend.wiring.flow.execution.FlowExecutionService
import me.snoty.core.flow.FlowId
import me.snoty.core.flow.Workflow
import me.snoty.core.node.NodeId
import me.snoty.core.user.UserId
import kotlin.time.Instant

class TestFlowExecutionService : FlowExecutionService {
	data class FlowEntry(val flowId: FlowId, val logs: MutableList<NodeLogEntryDto>)

	private val logs = mutableMapOf<String, FlowEntry>()

	override suspend fun create(jobId: String, flow: Workflow, triggeredBy: FlowTriggerReason) {
		logs[jobId] = FlowEntry(flowId = flow.id, logs = mutableListOf())
	}

	override suspend fun record(jobId: String, entry: NodeLogEntry): NodeLogEntryDto {
		val nodeLogEntryDto = NodeLogEntryDto(
			id = randomString(),
			timestamp = entry.timestamp,
			level = entry.level,
			message = entry.message,
			node = entry.node,
		)
		logs[jobId]?.logs?.add(nodeLogEntryDto)
		return nodeLogEntryDto
	}

	override suspend fun record(jobId: String, entry: NodeDataEntry) {
		// NOOP
	}

	override suspend fun setExecutionStatus(jobId: String, status: FlowExecutionStatus) {
		// NOOP
	}

	override fun query(userId: UserId): Flow<EnumeratedFlowExecution> = throw NotImplementedError()
	override fun query(flow: Workflow, startFrom: String?, limit: Int): Flow<FlowExecution> = throw NotImplementedError()

	override fun queryData(flow: Workflow, jobId: String): Flow<NodeDataEntryDto> = throw NotImplementedError()
	override suspend fun queryData(flow: Workflow, nodeIds: Set<NodeId>, before: Instant?) = throw NotImplementedError()

	override suspend fun deleteAll(flow: Workflow) = throw NotImplementedError()
}
