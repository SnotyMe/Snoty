package me.snoty.backend.notification

import com.mongodb.kotlin.client.model.Filters
import me.snoty.extension.notification.NotificationAttributes
import org.bson.Document
import org.bson.conversions.Bson

interface MongoNotificationBase {
	val attributes: Document
}

fun NotificationAttributes.toDocument() = Document(this.toSortedMap())

fun buildAttributesFilter(attributes: NotificationAttributes): Bson =
	Filters.eq(MongoNotificationBase::attributes, attributes.toDocument())
