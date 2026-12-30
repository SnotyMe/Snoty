package me.snoty.backend.wiring.node

import me.snoty.backend.database.mongo.toFlowId
import me.snoty.backend.database.mongo.toNodeId
import me.snoty.core.node.NodeType
import me.snoty.core.user.UserId
import me.snoty.node.FlowNode
import me.snoty.node.NodePosition
import me.snoty.node.NodeProperties
import me.snoty.node.NodeSettings
import me.snoty.node.StandaloneNode
import org.bson.Document
import org.bson.codecs.pojo.annotations.BsonId
import org.bson.types.ObjectId
import kotlin.time.Instant

/**
 * Low-level representation of a flow graph node gotten using `$graphLookup`
 * This class is used to serialize and deserialize flow graphs from the database.
 */
data class MongoNode(
	@BsonId
	val _id: ObjectId = ObjectId(),
	val flowId: ObjectId,
	val userId: UserId,
	val type: NodeType,
	val name: String,
	val position: NodePosition,
	val properties: NodeProperties = NodeProperties(),
	val settings: Document,
	val next: List<ObjectId>?,
	val createdAt: Instant,
	val modifiedAt: Instant,
)

fun MongoNode.toStandalone(settings: NodeSettings) = StandaloneNode(
	id = _id.toNodeId(),
	flowId = flowId.toFlowId(),
	userId = userId,
	type = type,
	name = name,
	position = position,
	properties = properties,
	createdAt = createdAt,
	modifiedAt = modifiedAt,
	settings = settings,
)

fun MongoNode.toRelational(settings: NodeSettings): FlowNode = FlowNode(
	id = _id.toNodeId(),
	flowId = flowId.toFlowId(),
	userId = userId,
	type = type,
	name = name,
	position = position,
	properties = properties,
	settings = settings,
	createdAt = createdAt,
	modifiedAt = modifiedAt,
	next = next?.map(ObjectId::toNodeId) ?: emptyList(),
)
