package me.snoty.backend.wiring.flow

import me.snoty.backend.dev.randomString
import me.snoty.backend.test.node
import me.snoty.backend.test.nodeMetadata
import me.snoty.backend.wiring.node.registry.NodeRegistryInternal
import me.snoty.core.flow.FlowId
import me.snoty.core.flow.WorkflowSettings
import me.snoty.core.flow.WorkflowWithNodes
import me.snoty.core.user.UserId
import me.snoty.extension.data.NodeInput
import me.snoty.node.FlowNode
import me.snoty.node.NodeHandleContext
import me.snoty.node.NodeHandler
import me.snoty.node.NodeWithSettings
import me.snoty.node.metadata.NodeStereotype
import kotlin.time.Clock
import kotlin.uuid.Uuid

fun relationalFlow(
	vararg nodes: FlowNode,
) = WorkflowWithNodes(
	id = FlowId(randomString()),
	userId = UserId(Uuid.generateV7().toString()),
	name = randomString(),
	settings = WorkflowSettings(),
	createdAt = Clock.System.now(),
	modifiedAt = Clock.System.now(),
	nodes = nodes.toList(),
)

object EmitHandler : NodeHandler {
	val metadata = nodeMetadata(
		"emit",
		NodeStereotype.MIDDLE,
	)

	context(ctx: NodeHandleContext)
	override suspend fun process(node: NodeWithSettings, input: NodeInput) = input
}
fun NodeRegistryInternal.registerEmitHandler() {
	registerHandler(EmitHandler.metadata, EmitHandler)
}
fun emitNode(vararg next: FlowNode) = node(
	type = EmitHandler.metadata.type.value,
	next = next.toList(),
	makeId = ::randomString,
)
