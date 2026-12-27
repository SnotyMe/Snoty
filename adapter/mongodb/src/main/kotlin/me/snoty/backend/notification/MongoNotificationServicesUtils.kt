package me.snoty.backend.notification

import com.mongodb.client.model.mql.MqlBoolean
import com.mongodb.client.model.mql.MqlValues.current
import com.mongodb.client.model.mql.MqlValues.of
import com.mongodb.kotlin.client.model.Filters
import me.snoty.extension.notification.NotificationAttributes
import org.bson.Document
import org.bson.conversions.Bson
import com.mongodb.client.model.Filters as JavaFilters

interface MongoNotificationBase {
	val attributes: Document
}

fun NotificationAttributes.toDocument() = Document(this.toSortedMap())

fun buildAttributesFilter(attributes: NotificationAttributes): Bson =
	Filters.eq(MongoNotificationBase::attributes, attributes.toDocument())

/**
 * Matches documents whose attributes contain every key/value in [attributes]
 * Takes keys containing dots literally (e.g. `flow.id`)
 */
fun buildAttributesContainFilter(attributes: NotificationAttributes): Bson {
	val stored = current().getDocument(MongoNotificationBase::attributes.name)

	val conditions = attributes.map { (key, value) ->
		stored.getString(key).eq(of(value))
	}

	return JavaFilters.expr(conditions.fold(of(true), MqlBoolean::and))
}
