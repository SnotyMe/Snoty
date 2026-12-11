package me.snoty.backend.notifications

import kotlinx.coroutines.flow.Flow
import me.snoty.core.notification.NotificationId
import me.snoty.core.user.UserId
import me.snoty.extension.notification.Notification
import me.snoty.extension.notification.NotificationAttributes

interface NotificationService {
	suspend fun send(userId: UserId, attributes: NotificationAttributes, title: String, description: String? = null): Notification

	suspend fun resolve(userId: UserId, attributes: NotificationAttributes)
	suspend fun resolve(userId: UserId, id: NotificationId)

	fun findByUser(userId: UserId): Flow<Notification>
	suspend fun unresolvedByUser(userId: UserId): Long

	/**
	 * @return true if the notification was deleted, false if it didn't exist
	 */
	suspend fun delete(userId: UserId, id: NotificationId): Boolean
}
