package me.snoty.node

import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.NodeOutput

/**
 * Executes whatever logic is needed for ONE specific node type.
 *
 * This can be fetching data from an LMS, mapping data, publishing results, etc.
 */
interface NodeHandler {
	context(ctx: NodeHandleContext)
	suspend fun process(node: NodeWithSettings, input: NodeInput): NodeOutput
}
