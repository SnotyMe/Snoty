package me.snoty.backend.notification

import kotlinx.serialization.json.Json
import me.snoty.backend.database.sql.utils.jsonMaybeB
import me.snoty.backend.database.sql.utils.notificationId
import me.snoty.backend.database.sql.utils.utcTimestamp
import me.snoty.core.notification.NotificationId
import me.snoty.extension.notification.AdminNotification
import me.snoty.extension.notification.NotificationAttributes
import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.core.dao.id.IdTable
import org.koin.core.annotation.Single
import kotlin.uuid.Uuid

@Single(binds = [Table::class])
class AdminNotificationTable(json: Json) : IdTable<NotificationId>("admin_notification") {
	override val id = notificationId("id").clientDefault {
		NotificationId(Uuid.generateV7().toString())
	}.entityId()

	/**
	 * Identifies the Notification. Used to deduplicate and resolve it.
	 * Always written with sorted keys: SQLite compares JSON as plain text, so key order matters there.
	 */
	val attributes = jsonMaybeB<NotificationAttributes>("attributes", json)
	val extraAttributes = jsonMaybeB<NotificationAttributes>("extra_attributes", json)

	/**
	 * Set to null when the notification is resolved. Due to the fact that null != null (lol), it'll allow multiple resolved notifications.
	 */
	val open = bool("open").nullable().default(true)

	val resolvedAt = utcTimestamp("resolved_at").nullable().default(null)

	val count = integer("count").default(1)
	val lastSeenAt = utcTimestamp("last_seen_at", defaultNow = true)

	val title = text("title")
	val description = text("description").nullable()

	init {
		uniqueIndex("admin_notification_attributes_open_unique", attributes, open)

		check("admin_notification_open_resolved_at_consistent") {
			((open eq true) and (resolvedAt eq null)) or
				((open eq null) and (resolvedAt neq null))
		}
	}
}

fun ResultRow.toAdminNotification(notificationTable: AdminNotificationTable) = AdminNotification(
	id = this[notificationTable.id].value,
	attributes = this[notificationTable.attributes] + this[notificationTable.extraAttributes],
	resolvedAt = this[notificationTable.resolvedAt],
	lastSeenAt = this[notificationTable.lastSeenAt],
	count = this[notificationTable.count],
	title = this[notificationTable.title],
	description = this[notificationTable.description],
)
