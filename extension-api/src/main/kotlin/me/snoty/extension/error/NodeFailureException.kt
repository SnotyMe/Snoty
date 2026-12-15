package me.snoty.extension.error

import me.snoty.extension.notification.NotificationAttributes

open class NodeFailureException(
	val type: String? = null,
	val title: String,
	val description: String? = null,
	val attributes: NotificationAttributes? = null,
	/**
	 * Whether the error type is known and handled well enough through the exception
	 * If false, Snoty will raise the error to the application administrator for further inspection
	 * (usually, this is an opportunity to add explicit error handling for this scenario)
	 */
	val graceful: Boolean = true,
	cause: Throwable? = null,
) : RuntimeException(description?.let { "$title: $it" } ?: title, cause)

@Throws(NodeFailureException::class)
fun fail(
	title: String,
	description: String? = null,
	type: String? = null,
	attributes: NotificationAttributes? = null,
	graceful: Boolean = true,
): Nothing = throw NodeFailureException(
	type = type,
	title = title,
	description = description,
	attributes = attributes,
	graceful = graceful,
)
