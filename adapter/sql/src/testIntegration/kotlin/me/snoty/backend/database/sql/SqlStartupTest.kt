package me.snoty.backend.database.sql

import kotlinx.coroutines.runBlocking
import me.snoty.backend.database.sql.migrations.DynamicTableManager
import me.snoty.backend.database.sql.migrations.SqlMigrator
import me.snoty.backend.database.utils.SqlTableRegistryImpl
import me.snoty.backend.test.TestBuildInfo
import org.junit.jupiter.api.Test
import org.koin.core.Koin

class SqlStartupTest {
	val connections = testDatabaseProvider.getConnections {}

	@Test
	fun testStartup() = runBlocking {
		val buildInfo = TestBuildInfo.copy(version = "999.999.999")
		val koin = Koin()
		val tableRegistry = SqlTableRegistryImpl(koin)

		val dbMigrator = SqlMigrator(
			dataSource = connections.second,
			database = connections.first,
			buildInfo = buildInfo,
			koin = koin,
			sqlTableRegistry = tableRegistry,
			dynamicTableManager = DynamicTableManager(connections.first, tableRegistry)
		)

		dbMigrator.migrate()
	}
}
