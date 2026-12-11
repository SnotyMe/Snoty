package me.snoty.core.flow

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.Serializable
import me.snoty.core.user.UserId
import me.snoty.node.FlowNode
import org.slf4j.event.Level
import kotlin.time.Instant

interface Workflow {
	val id: FlowId
	val name: String
	val userId: UserId
	val settings: WorkflowSettings
	val createdAt: Instant
	val modifiedAt: Instant
}

@Serializable
data class WorkflowSettings(
	@EncodeDefault(EncodeDefault.Mode.NEVER)
	val defaultLogLevel: Level = Level.INFO,
)

/**
 * High-Level representation of a workflow, without any nodes.
 */
@Serializable
data class StandaloneWorkflow(
	override val id: FlowId,
	override val name: String,
	override val userId: UserId,
	override val settings: WorkflowSettings,
	override val createdAt: Instant,
	override val modifiedAt: Instant,
) : Workflow

/**
 * High-Level representation of a workflow, with the involved nodes.
 */
@Serializable
data class WorkflowWithNodes(
	override val id: FlowId,
	override val name: String,
	override val userId: UserId,
	override val settings: WorkflowSettings,
	override val createdAt: Instant,
	override val modifiedAt: Instant,
	/**
	 * A list of all nodes.
	 * These nodes are normalized. Can include nodes not connected to anything.
	 */
	val nodes: List<FlowNode>,
) : Workflow
