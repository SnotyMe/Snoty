package me.snoty.backend.wiring.flow.execution

import com.mongodb.client.model.Accumulators
import com.mongodb.client.model.Aggregates
import com.mongodb.client.model.Filters
import com.mongodb.client.model.IndexModel
import com.mongodb.client.model.IndexOptions
import com.mongodb.client.model.Indexes
import com.mongodb.client.model.Projections
import com.mongodb.client.model.Sorts
import com.mongodb.client.model.Updates
import com.mongodb.kotlin.client.coroutine.MongoDatabase
import com.mongodb.kotlin.client.model.Projections.projection
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapConcat
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import me.snoty.backend.data.MongoIntermediateDataMapper
import me.snoty.backend.database.mongo.Aggregations
import me.snoty.backend.database.mongo.FLOW_COLLECTION_NAME
import me.snoty.backend.database.mongo.FLOW_EXECUTION_COLLECTION_NAME
import me.snoty.backend.database.mongo.FLOW_EXECUTION_DATA_COLLECTION_NAME
import me.snoty.backend.database.mongo.aggregate
import me.snoty.backend.database.mongo.createIndexes
import me.snoty.backend.database.mongo.objectId
import me.snoty.backend.database.mongo.toFlowId
import me.snoty.backend.database.mongo.upsertOne
import me.snoty.backend.scheduling.FlowTriggerReason
import me.snoty.backend.scheduling.SchedulingSettings
import me.snoty.backend.wiring.execution.EnumeratedFlowExecution
import me.snoty.backend.wiring.execution.FlowExecution
import me.snoty.backend.wiring.execution.FlowExecutionStatus
import me.snoty.backend.wiring.execution.NodeDataEntry
import me.snoty.backend.wiring.execution.NodeDataEntryDto
import me.snoty.backend.wiring.execution.NodeLogEntry
import me.snoty.backend.wiring.execution.NodeLogEntryDto
import me.snoty.backend.wiring.flow.MongoWorkflow
import me.snoty.core.flow.Workflow
import me.snoty.core.node.NodeId
import me.snoty.core.user.UserId
import org.bson.codecs.pojo.annotations.BsonId
import org.bson.types.ObjectId
import org.koin.core.annotation.Single
import java.util.concurrent.TimeUnit
import kotlin.time.Clock
import kotlin.time.Instant

@Single
class MongoFlowExecutionService(
	private val intermediateDataMapper: MongoIntermediateDataMapper,
	db: MongoDatabase,
	schedulingSettings: SchedulingSettings,
) : FlowExecutionService {
	private val collection = db.getCollection<MongoExecutionLogs>(FLOW_EXECUTION_COLLECTION_NAME)
	private val dataCollection = db.getCollection<MongoExecutionData>(FLOW_EXECUTION_DATA_COLLECTION_NAME)

	init {
		@OptIn(DelicateCoroutinesApi::class) // the indexes are non-critical and should just *eventually* be created
		GlobalScope.launch(Dispatchers.IO) {
			createIndexes(
				collection,
				IndexModel(Indexes.descending(MongoExecutionLogs::flowId.name)),
				IndexModel(
					Indexes.descending(MongoExecutionLogs::creationDate.name),
					IndexOptions()
						.name(MongoExecutionLogs::creationDate.name)
						.expireAfter(schedulingSettings.executionTtl.inWholeMinutes, TimeUnit.MINUTES),
				),
				IndexModel(Indexes.descending(MongoExecutionLogs::flowId.name, MongoExecutionLogs::creationDate.name)),
			)

			createIndexes(
				dataCollection,
				IndexModel(
					// used by the queryData aggregation - it filters by Flow and Node
					Indexes.descending(
						MongoExecutionData::flowId.name,
						"${MongoExecutionData::entries.name}.${MongoNodeDataEntry::node.name}",
					),
				),
				IndexModel(
					Indexes.descending(MongoExecutionData::creationDate.name),
					IndexOptions()
						.name(MongoExecutionData::creationDate.name)
						.expireAfter(schedulingSettings.executionTtl.inWholeMinutes, TimeUnit.MINUTES),
				),
			)
		}
	}

	override suspend fun create(jobId: String, flow: Workflow, triggeredBy: FlowTriggerReason) {
		collection.insertOne(
			MongoExecutionLogs(
				_id = jobId,
				flowId = flow.objectId,
				triggeredBy = triggeredBy,
				creationDate = Clock.System.now(),
				status = FlowExecutionStatus.RUNNING,
				logs = emptyList(),
			),
		)
		dataCollection.insertOne(
			MongoExecutionData(
				_id = jobId,
				flowId = flow.objectId,
				creationDate = Clock.System.now(),
				entries = emptyList(),
			),
		)
	}

	override suspend fun setExecutionStatus(jobId: String, status: FlowExecutionStatus) {
		collection.updateOne(
			Filters.eq(MongoExecutionLogs::_id.name, jobId),
			Updates.set(MongoExecutionLogs::status.name, status),
		)
	}

	override suspend fun record(jobId: String, entry: NodeLogEntry): NodeLogEntryDto {
		val entryDto = NodeLogEntryDto(
			id = ObjectId().toString(),
			timestamp = entry.timestamp,
			level = entry.level,
			message = entry.message,
			node = entry.node,
		)
		collection.updateOne(
			Filters.eq(MongoExecutionLogs::_id.name, jobId),
			Updates.push(MongoExecutionLogs::logs.name, entryDto),
		)
		return entryDto
	}

	override suspend fun record(jobId: String, entry: NodeDataEntry) {
		val entryDto = MongoNodeDataEntry(
			node = entry.node,
			timestamp = entry.timestamp,
			data = entry.data.map(intermediateDataMapper::mapToDb),
		)
		dataCollection.upsertOne(
			Filters.eq(MongoExecutionData::_id.name, jobId),
			Updates.push(MongoExecutionData::entries.name, entryDto),
		)
	}

	override fun query(userId: UserId): Flow<EnumeratedFlowExecution> {
		val flow = "flow"

		data class MongoFlowExecution(
			val jobId: String,
			@BsonId
			val flowId: ObjectId,
			val status: FlowExecutionStatus,
			val triggeredBy: FlowTriggerReason?,
			val startDate: Instant,
		) {
			fun toFlowExecution() = EnumeratedFlowExecution(
				jobId = jobId,
				flowId = flowId.toFlowId(),
				triggeredBy = triggeredBy ?: FlowTriggerReason.Unknown,
				timestamp = startDate,
				status = status,
			)
		}

		return collection.aggregate<MongoFlowExecution>(
			Aggregates.sort(Sorts.descending(MongoExecutionLogs::flowId.name, MongoExecutionLogs::creationDate.name)),
			Aggregates.group(
				MongoExecutionLogs::flowId.projection,
				Accumulators.first(MongoFlowExecution::jobId.name, MongoExecutionLogs::_id.projection),
				Accumulators.first(MongoFlowExecution::flowId.name, MongoExecutionLogs::flowId.projection),
				Accumulators.first(MongoFlowExecution::status.name, MongoExecutionLogs::status.projection),
				Accumulators.first(MongoFlowExecution::startDate.name, MongoExecutionLogs::creationDate.projection),
			),
			Aggregates.lookup(
				/* from = */ FLOW_COLLECTION_NAME,
				// _id as the group makes the flowId be the _id
				/* localField = */ MongoExecutionLogs::_id.name,
				/* foreignField = */ MongoWorkflow::_id.name,
				/* as = */ flow,
			),
			Aggregates.match(Filters.elemMatch(flow, Filters.eq(MongoWorkflow::userId.name, userId))),
			Aggregations.project(
				Projections.exclude(flow),
			),
		).map { it.toFlowExecution() }
	}

	override fun query(flow: Workflow, startFrom: String?, limit: Int): Flow<FlowExecution> =
		collection.find(
			Filters.and(
				Filters.eq(MongoExecutionLogs::flowId.name, flow.objectId),
				if (startFrom != null) Filters.lt(MongoExecutionLogs::_id.name, startFrom) else Filters.empty(),
			),
		)
			.sort(Sorts.descending(MongoExecutionLogs::creationDate.name))
			.limit(limit)
			.map {
				it.run {
					FlowExecution(
						jobId = _id,
						flowId = flow.id,
						triggeredBy = triggeredBy ?: FlowTriggerReason.Unknown,
						timestamp = creationDate,
						status = status,
						logs = logs,
					)
				}
			}

	override fun queryData(flow: Workflow, jobId: String): Flow<NodeDataEntryDto> =
		dataCollection.find(
			Filters.and(
				Filters.eq(MongoExecutionData::flowId.name, flow.id.objectId),
				Filters.eq(MongoExecutionData::_id.name, jobId),
			),
		)
			.flatMapConcat { execution ->
				execution.entries.asFlow().map(MongoNodeDataEntry::toDto)
			}

	override suspend fun queryData(flow: Workflow, nodeIds: Set<NodeId>, before: Instant?): NodeDataEntryDto? {
		val entries = MongoExecutionData::entries.name
		val entryNode = "$entries.${MongoNodeDataEntry::node.name}"
		val entryTimestamp = "$entries.${MongoNodeDataEntry::timestamp.name}"
		val nodeIdValues = nodeIds.map { it.value }

		return dataCollection.aggregate<MongoNodeDataEntry>(
			Aggregates.match(
				Filters.and(
					Filters.eq(MongoExecutionData::flowId.name, flow.id.objectId),
					Filters.`in`(entryNode, nodeIdValues),
				),
			),
			Aggregates.unwind(MongoExecutionData::entries.projection),
			Aggregates.match(
				Filters.and(
					Filters.`in`(entryNode, nodeIdValues),
					if (before != null) Filters.lt(entryTimestamp, before) else Filters.empty(),
					Filters.exists("$entries.${MongoNodeDataEntry::data.name}.0"),
				),
			),
			Aggregates.sort(Sorts.descending(entryTimestamp)),
			Aggregates.limit(1),
			Aggregates.replaceRoot(MongoExecutionData::entries.projection),
		).firstOrNull()?.toDto()
	}

	override suspend fun deleteAll(flow: Workflow) {
		collection.deleteMany(Filters.eq(MongoExecutionLogs::flowId.name, flow.id.objectId))
		dataCollection.deleteMany(Filters.eq(MongoExecutionData::flowId.name, flow.id.objectId))
	}
}
