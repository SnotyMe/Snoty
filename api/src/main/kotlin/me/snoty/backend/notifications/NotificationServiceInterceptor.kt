package me.snoty.backend.notifications

import me.snoty.core.user.UserId
import me.snoty.extension.hook.HookRegistry
import me.snoty.extension.notification.NotificationAttributes
import me.snoty.extension.notification.NotificationSentHook
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single

@Single
class NotificationServiceInterceptor(
	@Named("adapter") private val delegate: NotificationService,
	private val hookRegistry: HookRegistry,
) : NotificationService by delegate {
	override suspend fun send(userId: UserId, attributes: NotificationAttributes, title: String, description: String?) =
		delegate.send(userId, attributes, title, description).also {
			hookRegistry.executeHooks(NotificationSentHook::class, it)
		}
}
