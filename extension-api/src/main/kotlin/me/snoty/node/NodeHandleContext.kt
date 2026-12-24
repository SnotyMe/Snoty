package me.snoty.node

import me.snoty.extension.data.NodeInput
import me.snoty.extension.flow.FlowHandleContext

interface NodeHandleContext : FlowHandleContext {
	val node: NodeWithSettings
	val input: NodeInput
}

context(ctx: NodeHandleContext)
inline val logger get() = ctx.logger
