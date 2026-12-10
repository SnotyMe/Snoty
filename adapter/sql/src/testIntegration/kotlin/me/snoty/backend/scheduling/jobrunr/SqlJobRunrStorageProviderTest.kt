package me.snoty.backend.scheduling.jobrunr

import me.snoty.backend.database.sql.testDatabaseProvider

class SqlJobRunrStorageProviderTest : JobRunrStorageProviderSpec() {
	private val databaseConnections = testDatabaseProvider.getConnections {}
	override val storageProvider = provideStorageProvider(databaseConnections.first, databaseConnections.second)
}
