package me.snoty.backend.wiring.flow.execution

import io.github.oshai.kotlinlogging.KotlinLogging
import me.snoty.backend.notifications.NotificationService
import me.snoty.backend.wiring.execution.unwrap
import me.snoty.backend.wiring.execution.unwrapNodeException
import me.snoty.core.flow.WorkflowWithNodes
import me.snoty.extension.errors.NodeFailureException
import me.snoty.extension.notification.Notification
import me.snoty.extension.notification.NotificationAttributes
import me.snoty.extension.observability.FLOW_ID
import me.snoty.extension.observability.NOTIFICATION_ID
import org.koin.core.annotation.Single
import org.slf4j.MDC

private const val FLOW_FAILURE = "flow.failure"

@Single
class FlowErrorHandling(
	private val notificationService: NotificationService
) {
	private val logger = KotlinLogging.logger {}

	fun getExceptionMessage(exception: Throwable): String {
		val nodeException = exception.unwrapNodeException()
		val failureException = nodeException?.cause as? NodeFailureException

		return listOfNotNull(failureException?.title, failureException?.description)
			.joinToString(" - ")
			.ifEmpty {
				"Unknown error"
			}
	}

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

		var notification: Notification? = null
		try {
			notification = notificationService.send(
				userId = flow.userId,
				attributes = attributes,
				title = failureException?.title ?: "Flow ${flow.name} failed",
				description = when (failureException) {
					null -> "Something went wrong during the execution of this Flow!"
					else -> failureException.description
				},
			)
		} finally {
			MDC.putCloseable(NOTIFICATION_ID.key, notification?.id?.value).use {
				if (failureException == null) {
					logger.error(exception) {
						"Unhandled error during Flow execution"
					}
					return@use
				}

				if (failureException.graceful) return@use

				logger.error(failureException) {
					"Something unexpected happened during Flow execution. This might be an opportunity to add explicit error handling for this scenario."
				}
			}
		}
	}
}
