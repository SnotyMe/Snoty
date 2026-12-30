package me.snoty.extension.data

import me.snoty.node.NodeHandleContext
import me.snoty.node.NodeSettings
import me.snoty.node.getSettings

context(ctx: NodeHandleContext)
inline fun <reified T : Any> eachInput(block: (T) -> Unit): NodeOutput = ctx.input
	.forEach {
		block(it.get())
	}
	.let { emptyList() }

context(ctx: NodeHandleContext)
inline fun <reified T : Any, reified Settings : NodeSettings> eachInputWithSettings(
	block: (T, Settings) -> Unit,
): NodeOutput {
	if (ctx.input.isEmpty()) return emptyList()

	val settings = ctx.node.getSettings<Settings>()

	for (element in ctx.input) {
		val data = element.get<T>()
		block(data, settings)
	}

	return emptyList()
}

context(ctx: NodeHandleContext)
inline fun <reified T : Any> mapInput(block: (T) -> NodeOutput): NodeOutput =
	ctx.input.flatMap {
		block(it.get<T>())
	}

context(ctx: NodeHandleContext)
inline fun <reified T : Any, reified Settings : NodeSettings> mapInputWithSettings(
	block: (T, Settings) -> NodeOutput,
): NodeOutput {
	if (ctx.input.isEmpty()) return emptyList()

	val settings = ctx.node.getSettings<Settings>()

	return ctx.input.flatMap {
		val data = it.get<T>()
		block(data, settings)
	}
}
