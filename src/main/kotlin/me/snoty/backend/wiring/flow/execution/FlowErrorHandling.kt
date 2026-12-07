package me.snoty.backend.wiring.flow.execution

import io.github.oshai.kotlinlogging.KotlinLogging
import me.snoty.backend.errors.NodeFailureException
import me.snoty.backend.notifications.NotificationAttributes
import me.snoty.backend.notifications.NotificationService
import me.snoty.backend.observability.FLOW_ID
import me.snoty.backend.wiring.execution.unwrap
import me.snoty.backend.wiring.execution.unwrapNodeException
import me.snoty.core.flow.WorkflowWithNodes
import org.koin.core.annotation.Single

private const val FLOW_FAILURE = "flow.failure"

@Single
class FlowErrorHandling(
	private val notificationService: NotificationService
) {
	private val logger = KotlinLogging.logger {}

	suspend fun handleFlowCompletion(exception: Throwable?, flow: WorkflowWithNodes) {
		val nodeException = exception?.unwrapNodeException()
		val failureException = nodeException?.cause as? NodeFailureException

		val attributes: NotificationAttributes = when (val node = nodeException?.node) {
			// success - clear all errors for this Flow
			null -> mapOf(FLOW_ID.key to flow.id.value)
			else -> {
				val baseAttributes = NotificationAttributes(failureException?.type ?: FLOW_FAILURE, flowId = flow.id, nodeId = node.id)
				when (val failureExceptionAttributes = failureException?.attributes) {
					null -> baseAttributes
					else -> baseAttributes + failureExceptionAttributes
				}
			}
		}

		if (exception == null) {
			notificationService.resolve(flow.userId, attributes)
			return
		}

		val exception = exception.unwrap()
		if (failureException == null) {
			logger.error(exception) {
				"Uncaught error during Flow execution"
			}
		}

		notificationService.send(
			userId = flow.userId,
			attributes = attributes,
			title = failureException?.title ?: "Flow ${flow.name} failed",
			description = when (failureException) {
				null -> "Something went wrong during the execution of this Flow!"
				else -> failureException.description
			},
		)
	}
}
