package me.snoty.backend.notification

import com.mongodb.client.model.FindOneAndUpdateOptions
import com.mongodb.client.model.IndexModel
import com.mongodb.client.model.IndexOptions
import com.mongodb.client.model.ReturnDocument
import com.mongodb.kotlin.client.coroutine.MongoDatabase
import com.mongodb.kotlin.client.model.Filters
import com.mongodb.kotlin.client.model.Indexes
import com.mongodb.kotlin.client.model.Sorts
import com.mongodb.kotlin.client.model.Updates
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import me.snoty.backend.database.mongo.objectId
import me.snoty.core.notification.NotificationId
import me.snoty.extension.notification.AdminNotification
import me.snoty.extension.notification.NotificationAttributes
import org.bson.Document
import org.bson.conversions.Bson
import org.bson.types.ObjectId
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single
import kotlin.time.Clock

@Single
@Named("adapter")
class MongoAdminNotificationService(db: MongoDatabase) : AdminNotificationServiceInternal {
	private val collection = db.getCollection<MongoAdminNotification>("admin_notifications")

	init {
		@OptIn(DelicateCoroutinesApi::class)
		GlobalScope.launch(Dispatchers.IO) {
			collection.createIndexes(
				listOf(
					IndexModel(
						Indexes.descending(MongoAdminNotification::attributes, MongoAdminNotification::resolvedAt),
						IndexOptions().unique(true),
					),
				),
			).collect()
		}
	}

	private fun buildUnresolvedFilter(matcher: Bson) = Filters.and(
		matcher,
		Filters.eq(MongoAdminNotification::resolvedAt, null),
	)

	override suspend fun send(
		matchAttributes: NotificationAttributes,
		title: String,
		description: String?,
		extraAttributes: NotificationAttributes,
	): AdminNotification {
		val filter = buildUnresolvedFilter(buildAttributesFilter(matchAttributes))
		val update = Updates.combine(
			Updates.setOnInsert(MongoAdminNotification::_id, ObjectId()),
			Updates.setOnInsert(MongoAdminNotification::attributes, matchAttributes.toDocument()),
			Updates.set(MongoAdminNotification::extraAttributes, Document(extraAttributes)),
			Updates.set(MongoAdminNotification::lastSeenAt, Clock.System.now()),
			Updates.set(MongoAdminNotification::title, title),
			Updates.set(MongoAdminNotification::description, description),
			Updates.inc(MongoAdminNotification::count, 1),
		)
		return collection.findOneAndUpdate(
			filter,
			update,
			FindOneAndUpdateOptions().upsert(true).returnDocument(ReturnDocument.AFTER),
		)
			?.toAdminNotification()
			// shouldn't happen because of upsert
			?: error("No notification inserted")
	}

	override suspend fun resolve(matchAttributes: NotificationAttributes) {
		val filter = buildUnresolvedFilter(buildAttributesFilter(matchAttributes))
		val update = Updates.set(MongoAdminNotification::resolvedAt, Clock.System.now())
		collection.updateOne(filter, update)
	}

	override suspend fun resolve(id: NotificationId) {
		val filter = buildUnresolvedFilter(Filters.eq(MongoAdminNotification::_id, id.value.objectId))
		val update = Updates.set(MongoAdminNotification::resolvedAt, Clock.System.now())
		collection.updateOne(filter, update)
	}

	override fun findAll(): Flow<AdminNotification> =
		collection.find()
			.sort(Sorts.descending(MongoAdminNotification::lastSeenAt))
			.map(MongoAdminNotification::toAdminNotification)

	override suspend fun countUnresolved(): Long =
		collection.countDocuments(Filters.eq(MongoAdminNotification::resolvedAt, null))

	override suspend fun delete(id: NotificationId): Boolean {
		val result = collection.deleteOne(
			Filters.eq(MongoAdminNotification::_id, id.value.objectId),
		)
		return result.deletedCount > 0
	}
}
