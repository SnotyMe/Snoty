package me.snoty.core.node

import kotlinx.serialization.Contextual
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.Serializable
import me.snoty.backend.wiring.node.NodePosition
import me.snoty.backend.wiring.node.NodeSettings
import me.snoty.core.flow.FlowId
import me.snoty.core.user.UserId
import org.slf4j.event.Level
import kotlin.time.Instant

interface Node {
	val id: NodeId
	val flowId: FlowId
	val userId: UserId
	val type: NodeType
	val name: String
	val position: NodePosition
	val properties: NodeProperties
	val createdAt: Instant
	val modifiedAt: Instant
}

/**
 * Node interface with already serialized NodeSettings
 */
interface NodeWithSettings : Node {
	val settings: NodeSettings
}

/**
 * Additional properties, some of them only applicable selectively
 */
@Serializable
data class NodeProperties(
	@EncodeDefault(EncodeDefault.Mode.NEVER)
	val logLevel: Level? = null,

	/**
	 * Only applies to [NodeStereotype.TRIGGER][me.snoty.backend.wiring.node.metadata.NodeStereotype.TRIGGER] Nodes
	 */
	@EncodeDefault(EncodeDefault.Mode.NEVER)
	val suspended: Boolean? = null,
)

/**
 * High-level representation of a node in the context of a flow.
 * Contains a list of the next nodes in the flow.
 */
@Serializable
data class FlowNode(
	override val id: NodeId,
	override val flowId: FlowId,
	override val userId: UserId,
	override val type: NodeType,
	override val name: String,
	override val position: NodePosition,
	override val properties: NodeProperties,
	override val settings: NodeSettings,
	override val createdAt: Instant,
	override val modifiedAt: Instant,
	val next: List<NodeId> = emptyList()
) : NodeWithSettings

@Serializable
data class StandaloneNode(
	override val id: NodeId,
	override val flowId: FlowId,
	override val userId: UserId,
	override val type: NodeType,
	override val name: String,
	override val position: NodePosition,
	override val properties: NodeProperties,
	override val createdAt: Instant,
	override val modifiedAt: Instant,
	@Contextual
	override val settings: NodeSettings,
) : NodeWithSettings

fun StandaloneNode.toRelational(next: List<NodeId>?) = FlowNode(
	id = id,
	flowId = flowId,
	userId = userId,
	type = type,
	name = name,
	settings = settings,
	position = position,
	properties = properties,
	createdAt = createdAt,
	modifiedAt = modifiedAt,
	next = next ?: emptyList(),
)

inline fun <reified T : NodeSettings> NodeWithSettings.getConfig(): T {
	return settings as T
}
