package me.snoty.backend.notification

import me.snoty.backend.database.mongo.MongoTest

class MongoAdminNotificationServiceTest : AdminNotificationServiceSpec() {
	private val mongoDB = MongoTest.getMongoDatabase {}

	override val notificationService = MongoAdminNotificationService(
		db = mongoDB,
	)
}
