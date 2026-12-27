package me.snoty.backend.notification

import me.snoty.extension.notification.AdminNotificationService
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single

/**
 * Placeholder, to be filled once intercepting functionality is needed
 */
@Single(binds = [AdminNotificationService::class, AdminNotificationServiceInternal::class])
class AdminNotificationServiceInterceptor(
	@Named("adapter") private val delegate: AdminNotificationServiceInternal,
) : AdminNotificationServiceInternal by delegate
