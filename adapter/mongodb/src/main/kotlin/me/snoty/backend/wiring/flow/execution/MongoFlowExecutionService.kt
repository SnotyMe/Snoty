package me.snoty.backend.wiring.flow.execution

import com.mongodb.MongoWriteException
import com.mongodb.client.model.*
import com.mongodb.kotlin.client.coroutine.MongoDatabase
import com.mongodb.kotlin.client.model.Projections.projection
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import me.snoty.backend.data.MongoIntermediateDataMapper
import me.snoty.backend.database.mongo.*
import me.snoty.backend.scheduling.FlowTriggerReason
import me.snoty.backend.wiring.execution.*
import me.snoty.backend.wiring.flow.FlowFeatureFlags
import me.snoty.backend.wiring.flow.MongoWorkflow
import me.snoty.core.flow.Workflow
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
	mongoDB: MongoDatabase,
	featureFlags: FlowFeatureFlags,
) : FlowExecutionService {
	private val logger = KotlinLogging.logger {}
	private val collection = mongoDB.getCollection<MongoExecutionLogs>(FLOW_EXECUTION_COLLECTION_NAME)
	private val dataCollection = mongoDB.getCollection<MongoExecutionData>(FLOW_EXECUTION_DATA_COLLECTION_NAME)

	init {
		@OptIn(DelicateCoroutinesApi::class) // the indexes are non-critical and should just *eventually* be created
		GlobalScope.launch(Dispatchers.IO) {
			val expirationIndex = MongoExecutionLogs::creationDate.name

			collection.createIndexes(
				listOf(
					IndexModel(Indexes.descending(MongoExecutionLogs::flowId.name)),
					IndexModel(
						Indexes.descending(MongoExecutionLogs::creationDate.name),
						IndexOptions()
							.name(expirationIndex)
							.expireAfter(featureFlags.expirationSeconds, TimeUnit.SECONDS)
					),
					IndexModel(Indexes.descending(MongoExecutionLogs::flowId.name, MongoExecutionLogs::creationDate.name)),
				),
			).retryWhen { cause, attempt ->
				if (attempt > 3) {
					logger.error(cause) { "Failed to create indexes on ${collection.namespace.fullName}" }
					return@retryWhen false
				}

				logger.debug { "Dropping index $expirationIndex on ${collection.namespace.fullName} because the expiration likely changed" }
				collection.dropIndex(expirationIndex)

				true
			}.collect()
		}
	}

	override suspend fun create(jobId: String, flow: Workflow, triggeredBy: FlowTriggerReason) {
		runCatching {
			collection.insertOne(
				MongoExecutionLogs(
					_id = jobId,
					flowId = flow.objectId,
					triggeredBy = triggeredBy,
					creationDate = Clock.System.now(),
					status = FlowExecutionStatus.RUNNING,
					logs = listOf()
				)
			)
		}.onFailure {
			// E11000 duplicate key error
			if (it !is MongoWriteException || it.code != 11000) throw it

			// was inserted already (by a previous attempt), let's just update that doc
			collection.upsertOne(
				Filters.eq(MongoExecutionLogs::_id.name, jobId),
				Updates.combine(
					Updates.set(MongoExecutionLogs::creationDate.name, Clock.System.now()),
					Updates.set(MongoExecutionLogs::status.name, FlowExecutionStatus.RUNNING),
				)
			)
		}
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
			previousNode = entry.previousNode,
			timestamp = entry.timestamp,
			data = entry.data.map(intermediateDataMapper::mapToDb),
		)
		dataCollection.upsertOne(
			Filters.eq(MongoExecutionData::_id.name, jobId),
			Updates.push(MongoExecutionData::outputs.name, entryDto),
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
				/* foreignField = */ MongoWorkflow ::_id.name,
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
			)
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
				Filters.eq(MongoExecutionLogs::flowId.name, flow.id.objectId),
				Filters.eq(MongoExecutionLogs::_id.name, jobId),
			)
		)
			.flatMapConcat { execution ->
				execution.outputs.asFlow().map {
					NodeDataEntryDto(
						timestamp = it.timestamp,
						node = it.node,
						previousNode = it.previousNode,
						data = it.data,
					)
				}
			}

	override suspend fun deleteAll(flow: Workflow) {
		collection.deleteMany(Filters.eq(MongoExecutionLogs::flowId.name, flow.id.objectId))
	}
}
