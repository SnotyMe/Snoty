package me.snoty.backend.notification

import me.snoty.core.user.UserId
import me.snoty.extension.hook.HookRegistry
import me.snoty.extension.notification.Notification
import me.snoty.extension.notification.NotificationAttributes
import me.snoty.extension.notification.NotificationSentHook
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single

@Single
class NotificationServiceInterceptor(
	@Named("adapter") private val delegate: NotificationService,
	private val hookRegistry: HookRegistry,
) : NotificationService by delegate {
	override suspend fun send(
		userId: UserId,
		matchAttributes: NotificationAttributes,
		title: String,
		description: String?,
		extraAttributes: NotificationAttributes,
	): Notification = delegate.send(
		userId = userId,
		matchAttributes = matchAttributes,
		title = title,
		description = description,
		extraAttributes = extraAttributes,
	).also {
		hookRegistry.executeHooks(NotificationSentHook::class, it)
	}
}
