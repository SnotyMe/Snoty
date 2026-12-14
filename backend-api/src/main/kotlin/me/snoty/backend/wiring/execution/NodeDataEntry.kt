package me.snoty.backend.wiring.execution

import io.ktor.openapi.*
import kotlinx.serialization.Contextual
import kotlinx.serialization.Serializable
import me.snoty.core.node.NodeId
import me.snoty.extension.data.NodeOutput
import org.bson.Document
import kotlin.time.Instant

data class NodeDataEntry(
	val timestamp: Instant,
	val node: NodeId,
	/**
	 * A single Node may be triggered by multiple input Nodes
	 * By keeping track of the previous Node, every Node run within a single execution is persisted as a distinct entry
	 *
	 * nullable because Trigger Nodes do not have a previous Node
	 */
	val previousNode: NodeId?,
	val data: NodeOutput,
)

@Serializable
data class NodeDataEntryDto(
	val timestamp: Instant,
	val node: NodeId,
	val previousNode: NodeId?,
	@JsonSchema.Type(JsonType.ARRAY)
	val data: List<@Contextual Document>,
)
