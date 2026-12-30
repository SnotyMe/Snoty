package me.snoty.backend.notification

import me.snoty.backend.database.mongo.toNotificationId
import me.snoty.core.user.UserId
import me.snoty.extension.notification.Notification
import org.bson.Document
import org.bson.codecs.pojo.annotations.BsonId
import org.bson.types.ObjectId
import kotlin.time.Instant

data class MongoNotification(
	@BsonId
	val _id: ObjectId,
	val userId: UserId,
	override val attributes: Document,
	val extraAttributes: Document = Document(),
	val resolvedAt: Instant? = null,
	val lastSeenAt: Instant,
	val count: Int,
	val title: String,
	val description: String? = null,
) : MongoNotificationBase

fun MongoNotification.toNotification() = Notification(
	id = _id.toNotificationId(),
	userId = userId,
	attributes = (attributes + extraAttributes).entries.associate { it.key to it.value.toString() },
	resolvedAt = resolvedAt,
	lastSeenAt = lastSeenAt,
	count = count,
	title = title,
	description = description,
)
