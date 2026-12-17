package me.snoty.backend.wiring.flow.execution

import me.snoty.backend.wiring.execution.NodeDataEntryDto
import me.snoty.core.node.NodeId
import org.bson.Document
import org.bson.types.ObjectId
import kotlin.time.Instant

data class MongoExecutionData(
	/**
	 * Execution ID
	 */
	val _id: String,
	val flowId: ObjectId,
	val creationDate: Instant,
	val entries: List<MongoNodeDataEntry>,
)

data class MongoNodeDataEntry(
	val timestamp: Instant,
	val node: NodeId,
	val data: List<Document>,
) {
	fun toDto(): NodeDataEntryDto = NodeDataEntryDto(
		timestamp = timestamp,
		node = node,
		data = data,
	)
}
