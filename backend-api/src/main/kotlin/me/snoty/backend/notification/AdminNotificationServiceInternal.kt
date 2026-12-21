package me.snoty.backend.notification

import kotlinx.coroutines.flow.Flow
import me.snoty.core.notification.NotificationId
import me.snoty.extension.notification.AdminNotification
import me.snoty.extension.notification.AdminNotificationService

interface AdminNotificationServiceInternal : AdminNotificationService {
	suspend fun resolve(id: NotificationId)

	fun findAll(): Flow<AdminNotification>
	suspend fun countUnresolved(): Long

	/**
	 * @return true if the notification was deleted, false if it didn't exist
	 */
	suspend fun delete(id: NotificationId): Boolean
}
