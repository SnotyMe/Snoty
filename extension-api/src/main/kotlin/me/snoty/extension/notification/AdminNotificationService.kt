package me.snoty.extension.notification

interface AdminNotificationService {
	/**
	 * @param matchAttributes used to match a Notification with its previous instance to deduplicate and increment its count
	 * @param extraAttributes additional attributes, for display only
	 */
	suspend fun send(
		matchAttributes: NotificationAttributes,
		title: String,
		description: String? = null,
		extraAttributes: NotificationAttributes = mapOf(),
	): AdminNotification

	suspend fun resolve(matchAttributes: NotificationAttributes)
}
