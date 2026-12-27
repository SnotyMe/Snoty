package me.snoty.backend.notification

import me.snoty.backend.database.sql.testDatabaseProvider
import me.snoty.backend.utils.snotyJson

class SqlAdminNotificationServiceTest : AdminNotificationServiceSpec() {
	val db = testDatabaseProvider.getDatabase {}

	private val notificationTable = AdminNotificationTable(snotyJson {})

	override val notificationService = SqlAdminNotificationService(db, notificationTable)
}
