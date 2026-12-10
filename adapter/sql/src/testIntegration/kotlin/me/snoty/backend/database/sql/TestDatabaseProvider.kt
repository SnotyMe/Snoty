package me.snoty.backend.database.sql

import org.flywaydb.core.Flyway
import org.flywaydb.core.api.migration.BaseJavaMigration
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import javax.sql.DataSource

interface TestDatabaseProvider {
	fun getDatabase(extraMigrations: List<BaseJavaMigration> = emptyList(), block: Database.() -> Unit): Database
		= getConnections(extraMigrations, block).first

	fun getConnections(extraMigrations: List<BaseJavaMigration> = emptyList(), block: Database.() -> Unit): Pair<Database, DataSource> {
		val connections = getConnections(block)
		val (db, dataSource) = connections

		val flyway = Flyway.configure()
			.loggers("slf4j")
			.dataSource(dataSource)
			.defaultSchema(getSchema(dataSource))
			.locations("classpath:db/migration", "classpath:db/vendor/${db.vendor}")
			.javaMigrations(*extraMigrations.toTypedArray())
			.validateMigrationNaming(true)
			.load()

		flyway.migrate()

		transaction(db = db) {
			block(db)
		}

		return connections
	}

	fun getConnections(block: Database.() -> Unit): Pair<Database, DataSource>

	fun getSchema(dataSource: DataSource): String? = dataSource.schema
}

val testDatabaseName: String? = System.getProperty("snoty.test.database")
val testDatabaseProvider: TestDatabaseProvider = when (testDatabaseName) {
	"sqlite" -> SQLiteTest
	"postgres" -> PostgresTest
	else -> error("Invalid database: $testDatabaseName")
}
