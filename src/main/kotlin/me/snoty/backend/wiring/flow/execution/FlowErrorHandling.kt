package me.snoty.backend.wiring.flow.execution

import io.github.oshai.kotlinlogging.KotlinLogging
import me.snoty.backend.notification.AdminNotificationServiceInternal
import me.snoty.backend.notification.NotificationService
import me.snoty.backend.wiring.execution.unwrap
import me.snoty.backend.wiring.execution.unwrapNodeException
import me.snoty.core.flow.WorkflowWithNodes
import me.snoty.extension.error.NodeFailureException
import me.snoty.extension.notification.Notification
import me.snoty.extension.notification.NotificationAttribute
import me.snoty.extension.notification.NotificationAttributes
import me.snoty.extension.observability.FLOW_ID
import me.snoty.extension.observability.NODE_ID
import me.snoty.extension.observability.NOTIFICATION_ID
import me.snoty.node.Node
import org.koin.core.annotation.Single
import org.slf4j.MDC

private const val FLOW_FAILURE = "flow.failure"

@Single
class FlowErrorHandling(
	private val notificationService: NotificationService,
	private val adminNotificationService: AdminNotificationServiceInternal,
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

	@Suppress("detekt:LongMethod")
	suspend fun handleFlowCompletion(exception: Throwable?, flow: WorkflowWithNodes) {
		val nodeException = exception?.unwrapNodeException()
		val failureException = nodeException?.unwrap() as? NodeFailureException

		val node = nodeException?.node

		val [matchAttributes: NotificationAttributes, extraAttributes: NotificationAttributes?] = when (node) {
			// success - clear all errors for this Flow
			null -> mapOf(FLOW_ID.key to flow.id.value) to null

			else -> {
				val baseAttributes = NotificationAttributes(
					failureException?.type ?: FLOW_FAILURE,
					flowId = flow.id,
					nodeId = node.id,
				)
				baseAttributes to failureException?.attributes
			}
		}

		if (exception == null) {
			notificationService.resolve(flow.userId, matchAttributes)
			return
		}

		val exception = exception.unwrap()

		var notification: Notification? = null
		try {
			notification = notificationService.send(
				userId = flow.userId,
				matchAttributes = matchAttributes,
				extraAttributes = extraAttributes.orEmpty(),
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
					sendExceptionAdminNotification(
						flow,
						node,
						title = "Unhandled error during Flow execution",
						exception = exception,
						type = null,
					)
					return@use
				}

				if (failureException.graceful) return@use

				logger.error(failureException) {
					"Something unexpected happened during Flow execution. This might be an opportunity to add explicit error handling for this scenario."
				}
				sendExceptionAdminNotification(
					flow,
					node,
					title = "Unexpected error during Flow execution",
					exception = exception,
					type = failureException.type,
				)
			}
		}
	}

	private suspend fun sendExceptionAdminNotification(flow: WorkflowWithNodes, node: Node?, title: String, exception: Throwable, type: String?) =
		adminNotificationService.send(
			matchAttributes = listOfNotNull(
				type?.let { NotificationAttribute.TYPE.key to it },
				FLOW_ID.key to flow.id.value,
				node?.let { NODE_ID.key to it.id.value },
			).toMap(),
			title = title,
			description = exception.toString(),
			extraAttributes = mapOf(
				NotificationAttribute.DEBUG_DETAILS_LANGUAGE.key to "java",
				NotificationAttribute.DEBUG_DETAILS_CONTENT.key to exception.stackTraceToString(),
			),
		)
}
