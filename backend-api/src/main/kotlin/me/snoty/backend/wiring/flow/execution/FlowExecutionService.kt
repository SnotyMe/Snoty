package me.snoty.backend.wiring.flow.execution

import kotlinx.coroutines.flow.Flow
import me.snoty.backend.scheduling.FlowTriggerReason
import me.snoty.backend.wiring.execution.*
import me.snoty.core.flow.Workflow
import me.snoty.core.node.NodeId
import me.snoty.core.user.UserId
import kotlin.time.Instant

interface FlowExecutionService {
	suspend fun create(jobId: String, flow: Workflow, triggeredBy: FlowTriggerReason)
	suspend fun record(jobId: String, entry: NodeLogEntry): NodeLogEntryDto
	suspend fun record(jobId: String, entry: NodeDataEntry)
	suspend fun setExecutionStatus(jobId: String, status: FlowExecutionStatus)

	fun query(userId: UserId): Flow<EnumeratedFlowExecution>
	fun query(flow: Workflow, startFrom: String?, limit: Int = 15): Flow<FlowExecution>

	fun queryData(flow: Workflow, jobId: String): Flow<NodeDataEntryDto>

	/**
	 * @param nodeIds limit lookup to those Nodes. ONLY SEARCHED FOR in the scope of the [flow]
	 * @param before if set, return the latest data entry before the given instant
	 */
	suspend fun queryData(flow: Workflow, nodeIds: Set<NodeId>, before: Instant?): NodeDataEntryDto?

	suspend fun deleteAll(flow: Workflow)
}
