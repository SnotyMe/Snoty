package me.snoty.backend.database.sql

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.plus
import me.snoty.backend.build.BuildInfo
import me.snoty.backend.database.sql.migrations.SqlMigrator
import me.snoty.backend.database.utils.SqlTableRegistry
import me.snoty.backend.test.TestBuildInfo
import me.snoty.backend.test.TestCodecRegistry
import me.snoty.backend.utils.bson.provideDocumentModuleProvider
import me.snoty.backend.utils.snotyJson
import org.jetbrains.exposed.v1.jdbc.Database
import org.junit.jupiter.api.Test
import org.koin.core.Koin
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import javax.sql.DataSource
import kotlin.test.assertTrue

class SqlStartupTest {
	private val koin = koinApplication {
		[val db, val dataSource] = testDatabaseProvider.getConnections {}
		modules(
			SqlAdapter().koinModule,
			module {
				single<Koin> { getKoin() }
				single<Database> { db }
				single<DataSource> { dataSource }
				single<Json> { snotyJson { serializersModule += provideDocumentModuleProvider(TestCodecRegistry) } }
				single<BuildInfo> { TestBuildInfo.copy(version = "999.999.999") }
			},
		)
	}.koin

	@Test
	fun testStartup() = runBlocking {
		assertTrue(koin.get<SqlTableRegistry>().getTables().isNotEmpty(), "No tables registered")
		koin.get<SqlMigrator>().migrate()
	}
}
