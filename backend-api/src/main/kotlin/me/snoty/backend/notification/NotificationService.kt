package me.snoty.backend.notification

import kotlinx.coroutines.flow.Flow
import me.snoty.core.notification.NotificationId
import me.snoty.core.user.UserId
import me.snoty.extension.notification.Notification
import me.snoty.extension.notification.NotificationAttributes

interface NotificationService {
	suspend fun send(
		userId: UserId,
		matchAttributes: NotificationAttributes,
		title: String,
		description: String? = null,
		extraAttributes: NotificationAttributes,
	): Notification

	suspend fun resolve(userId: UserId, matchAttributes: NotificationAttributes)
	suspend fun resolve(userId: UserId, id: NotificationId)

	fun findByUser(userId: UserId): Flow<Notification>
	suspend fun unresolvedByUser(userId: UserId): Long

	/**
	 * @return true if the notification was deleted, false if it didn't exist
	 */
	suspend fun delete(userId: UserId, id: NotificationId): Boolean
}
