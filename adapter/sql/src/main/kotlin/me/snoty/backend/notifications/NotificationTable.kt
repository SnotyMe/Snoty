package me.snoty.backend.notifications

import kotlinx.serialization.json.Json
import me.snoty.backend.database.sql.utils.jsonMaybeB
import me.snoty.backend.database.sql.utils.notificationId
import me.snoty.backend.database.sql.utils.userId
import me.snoty.core.notification.NotificationId
import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.core.dao.id.IdTable
import org.jetbrains.exposed.v1.datetime.CurrentTimestamp
import org.jetbrains.exposed.v1.datetime.timestamp
import org.koin.core.annotation.Single
import kotlin.uuid.Uuid

@Single(binds = [Table::class])
class NotificationTable(json: Json) : IdTable<NotificationId>("notification") {
	override val id = notificationId("id").clientDefault {
		NotificationId(Uuid.generateV7().toString())
	}.entityId()
	val userId = userId("user_id")
	val attributes = jsonMaybeB<NotificationAttributes>("attributes", json)
	/**
	 * Set to null when the notification is resolved. Due to the fact that null != null (lol), it'll allow multiple resolved notifications.
	 */
	val open = bool("open").nullable().default(true)

	val resolvedAt = timestamp("resolved_at").nullable().default(null)

	val count = integer("count").default(1)
	val lastSeenAt = timestamp("last_seen_at").defaultExpression(CurrentTimestamp)

	val title = text("title")
	val description = text("description").nullable()

	init {
		uniqueIndex("notification_user_id_attributes_open_unique", userId, attributes, open)

		check("notification_open_resolved_at_consistent") {
			((open eq true) and (resolvedAt eq null)) or
				((open eq null) and (resolvedAt neq null))
		}
	}
}

fun ResultRow.toNotification(notificationTable: NotificationTable) = Notification(
	id = this[notificationTable.id].value,
	userId = this[notificationTable.userId],
	attributes = this[notificationTable.attributes],
	resolvedAt = this[notificationTable.resolvedAt],
	lastSeenAt = this[notificationTable.lastSeenAt],
	count = this[notificationTable.count],
	title = this[notificationTable.title],
	description = this[notificationTable.description],
)
