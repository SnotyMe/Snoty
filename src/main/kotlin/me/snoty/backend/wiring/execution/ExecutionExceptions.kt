package me.snoty.backend.wiring.execution

import me.snoty.extension.error.NodeFailureException
import me.snoty.node.Node

/**
 * A single node has failed to execute.
 */
class NodeExecutionException(val node: Node, wrapped: Throwable) : Exception(wrapped)

/**
 * An entire flow has failed to execute.
 */
class FlowExecutionException(nodeException: Throwable) : Exception(nodeException)

fun Throwable.unwrap(): Throwable = when (this) {
	is FlowExecutionException -> cause?.unwrap() ?: this
	is NodeExecutionException -> cause?.unwrap() ?: this
	is Exception if cause is NodeFailureException -> cause?.unwrap() ?: this
	else -> this
}

fun Throwable.unwrapNodeException(): NodeExecutionException? = when (this) {
	is FlowExecutionException -> cause?.unwrapNodeException()
	is NodeExecutionException -> this
	else -> null
}
