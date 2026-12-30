package me.snoty.backend.wiring.flow.execution

import kotlinx.coroutines.flow.Flow
import me.snoty.backend.data.SqlIntermediateDataMapper
import me.snoty.backend.database.sql.flowTransaction
import me.snoty.backend.database.sql.suspendTransaction
import me.snoty.backend.database.sql.utils.jsonArrayLength
import me.snoty.backend.scheduling.FlowTriggerReason
import me.snoty.backend.wiring.execution.EnumeratedFlowExecution
import me.snoty.backend.wiring.execution.FlowExecution
import me.snoty.backend.wiring.execution.FlowExecutionStatus
import me.snoty.backend.wiring.execution.NodeDataEntry
import me.snoty.backend.wiring.execution.NodeDataEntryDto
import me.snoty.backend.wiring.execution.NodeLogEntry
import me.snoty.backend.wiring.execution.NodeLogEntryDto
import me.snoty.backend.wiring.flow.FlowTable
import me.snoty.core.flow.Workflow
import me.snoty.core.node.NodeId
import me.snoty.core.user.UserId
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.alias
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.andIfNotNull
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.inSubQuery
import org.jetbrains.exposed.v1.core.joinQuery
import org.jetbrains.exposed.v1.core.less
import org.jetbrains.exposed.v1.core.max
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.insertReturning
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import org.jetbrains.exposed.v1.jdbc.upsert
import org.koin.core.annotation.Single
import kotlin.time.Clock
import kotlin.time.Instant

@Single
class SqlFlowExecutionService(
	private val db: Database,
	private val intermediateDataMapper: SqlIntermediateDataMapper,
	private val flowTable: FlowTable,
	private val flowExecutionTable: FlowExecutionTable,
	private val flowExecutionLogTable: FlowExecutionLogTable,
	private val flowExecutionDataTable: FlowExecutionDataTable,
) : FlowExecutionService {
	override suspend fun create(
		jobId: String,
		flow: Workflow,
		triggeredBy: FlowTriggerReason,
	) = db.suspendTransaction<Unit> {
		flowExecutionTable.upsert {
			it[id] = jobId
			it[this.flowId] = flow.id
			it[this.triggeredBy] = triggeredBy
			it[this.triggeredAt] = Clock.System.now()
			it[this.status] = FlowExecutionStatus.RUNNING
		}
	}

	override suspend fun record(jobId: String, entry: NodeLogEntry): NodeLogEntryDto = db.suspendTransaction {
		flowExecutionLogTable.insertReturning {
			it[executionId] = jobId
			it[timestamp] = entry.timestamp
			it[level] = entry.level
			it[message] = entry.message
			it[node] = entry.node
		}.single()
			.toLogEntryDto(flowExecutionLogTable)
	}

	override suspend fun record(jobId: String, entry: NodeDataEntry): Unit = db.suspendTransaction {
		flowExecutionDataTable.insert {
			it[executionId] = jobId
			it[timestamp] = entry.timestamp
			it[node] = entry.node
			it[data] = entry.data.map(intermediateDataMapper::mapToDb)
		}
	}

	override suspend fun setExecutionStatus(jobId: String, status: FlowExecutionStatus) = db.suspendTransaction<Unit> {
		flowExecutionTable.update(where = { flowExecutionTable.id eq jobId }) {
			it[this.status] = status
		}
	}

	override fun query(userId: UserId): Flow<EnumeratedFlowExecution> = db.flowTransaction {
		val lastFlowId = flowExecutionTable.flowId.alias("last_flow_id")
		val lastTriggeredAt = flowExecutionTable.triggeredAt.max().alias("last_triggered_at")
		flowExecutionTable
			.joinQuery(on = {
				flowExecutionTable.flowId eq lastFlowId.aliasOnlyExpression() and
					(flowExecutionTable.triggeredAt eq lastTriggeredAt.aliasOnlyExpression())
			}) {
				flowExecutionTable.select(lastFlowId, lastTriggeredAt)
					.where { flowExecutionTable.flowId inSubQuery flowTable.select(flowTable.id).where { flowTable.userId eq userId } }
					.groupBy(flowExecutionTable.flowId)
			}
			.selectAll()
			.map {
				EnumeratedFlowExecution(
					jobId = it[flowExecutionTable.id].value,
					flowId = it[flowExecutionTable.flowId].value,
					triggeredBy = it[flowExecutionTable.triggeredBy],
					timestamp = it[flowExecutionTable.triggeredAt],
					status = it[flowExecutionTable.status],
				)
			}
	}

	override fun query(
		flow: Workflow,
		startFrom: String?,
		limit: Int,
	): Flow<FlowExecution> = db.flowTransaction {
		val executions = flowExecutionTable.selectAll()
			.where {
				(flowExecutionTable.flowId eq flow.id) andIfNotNull (startFrom?.let { flowExecutionTable.id less it })
			}
			.orderBy(flowExecutionTable.triggeredAt to SortOrder.DESC)
			.limit(limit)
			.toList()

		val logs = flowExecutionLogTable.selectAll()
			.where { flowExecutionLogTable.executionId inList executions.map { it[flowExecutionTable.id] } }
			.orderBy(flowExecutionLogTable.timestamp to SortOrder.DESC)
			.toList()
			.groupBy { it[flowExecutionLogTable.executionId].value }

		executions.map { execution ->
			FlowExecution(
				jobId = execution[flowExecutionTable.id].value,
				flowId = execution[flowExecutionTable.flowId].value,
				triggeredBy = execution[flowExecutionTable.triggeredBy],
				timestamp = execution[flowExecutionTable.triggeredAt],
				status = execution[flowExecutionTable.status],
				logs = logs[execution[flowExecutionTable.id].value]?.map {
					it.toLogEntryDto(flowExecutionLogTable)
				} ?: emptyList(),
			)
		}
	}

	override fun queryData(flow: Workflow, jobId: String): Flow<NodeDataEntryDto> = db.flowTransaction {
		flowExecutionDataTable
			.join(flowExecutionTable, JoinType.INNER)
			.select(flowExecutionDataTable.columns)
			.where { (flowExecutionTable.flowId eq flow.id) and (flowExecutionDataTable.executionId eq jobId) }
			.map {
				it.toNodeDataEntryDto(flowExecutionDataTable)
			}
	}

	override suspend fun queryData(flow: Workflow, nodeIds: Set<NodeId>, before: Instant?): NodeDataEntryDto? = db.suspendTransaction {
		flowExecutionDataTable
			.join(flowExecutionTable, JoinType.INNER)
			.select(flowExecutionDataTable.columns)
			.orderBy(flowExecutionDataTable.timestamp, SortOrder.DESC)
			.where {
				(flowExecutionTable.flowId eq flow.id) and
					(flowExecutionDataTable.node inList nodeIds) and
					(flowExecutionDataTable.data.jsonArrayLength() greater 0L) andIfNotNull
					before?.let { flowExecutionDataTable.timestamp less it }
			}
			.limit(1)
			.map { it.toNodeDataEntryDto(flowExecutionDataTable) }
			.firstOrNull()
	}

	override suspend fun deleteAll(flow: Workflow) = db.suspendTransaction<Unit> {
		flowExecutionTable.deleteWhere { flowExecutionTable.flowId eq flow.id }
	}

	/**
	 * @return count of deleted records
	 */
	suspend fun deleteBefore(before: Instant): Int = db.suspendTransaction {
		flowExecutionTable.deleteWhere { flowExecutionTable.triggeredAt less before }
	}
}
