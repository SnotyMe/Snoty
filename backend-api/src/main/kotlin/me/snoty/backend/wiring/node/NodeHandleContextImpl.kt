package me.snoty.backend.wiring.node

import me.snoty.extension.data.NodeInput
import me.snoty.extension.flow.FlowHandleContext
import me.snoty.node.NodeHandleContext
import me.snoty.node.NodeWithSettings

data class NodeHandleContextImpl(
	private val flowContext: FlowHandleContext,

	override val node: NodeWithSettings,
	override val input: NodeInput,
) : NodeHandleContext, FlowHandleContext by flowContext
