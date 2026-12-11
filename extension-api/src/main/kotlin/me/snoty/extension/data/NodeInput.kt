package me.snoty.extension.data

import me.snoty.node.NodeHandleContext
import me.snoty.utils.letOrNull

typealias NodeInput = Collection<IntermediateData>

// region getters
context(ctx: NodeHandleContext)
inline fun <reified T : Any> IntermediateData.getOrNull() = letOrNull { get<T>() }

context(ctx: NodeHandleContext)
inline fun <reified T : Any> IntermediateData.get() = ctx
	.intermediateDataMapperRegistry[this::class]
	.deserializeUnsafe(this, T::class)
// endregion
