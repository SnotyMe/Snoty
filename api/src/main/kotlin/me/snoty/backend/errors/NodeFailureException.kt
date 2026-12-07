package me.snoty.backend.errors

import me.snoty.backend.notifications.NotificationAttributes

open class NodeFailureException(
	val type: String? = null,
	val title: String,
	val description: String? = null,
	val attributes: NotificationAttributes? = null,
	cause: Throwable? = null,
) : RuntimeException(description?.let { "$title: $it" } ?: title, cause)
