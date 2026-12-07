package me.snoty.backend.notifications

import kotlinx.serialization.Serializable
import me.snoty.core.notification.NotificationId
import me.snoty.core.user.UserId
import kotlin.time.Instant


@Serializable
data class Notification(
	val id: NotificationId,
	val userId: UserId,
	val attributes: NotificationAttributes,
	val resolvedAt: Instant? = null,
	val lastSeenAt: Instant,
	val count: Int,

	val title: String,
	val description: String? = null,
)
