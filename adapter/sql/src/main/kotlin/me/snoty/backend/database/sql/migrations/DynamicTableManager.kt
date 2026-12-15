package me.snoty.backend.database.sql.migrations

import io.github.oshai.kotlinlogging.KotlinLogging
import me.snoty.backend.database.sql.suspendTransaction
import me.snoty.backend.database.utils.SqlTableRegistry
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.exists
import org.koin.core.annotation.Single

private val logger = KotlinLogging.logger {}

/**
 * Manages the lifecycle of custom Node Handler tables (node persistence & entity state)
 *
 * These tables depend on which nodes / plugins are installed, not on the schema version,
 * so they can't be owned by a versioned Flyway migration (which only runs once per database).
 * Instead, missing tables are created on every startup, *after* Flyway has run.
 * Therefore, managing any of them using Flyway is not possible. All future changes will have to go through this custom implementation.
 */
@Single
class DynamicTableManager(
	private val database: Database,
	private val sqlTableRegistry: SqlTableRegistry,
) {
	suspend fun manageTables(): Unit = database.suspendTransaction {
		createMissingTables(sqlTableRegistry.getEntityStateTables() + sqlTableRegistry.getNodePersistenceTables())
	}
}

fun createMissingTables(tables: List<Table>): List<Table> {
	val missing = tables.filterNot(Table::exists)
	if (missing.isEmpty()) return missing

	logger.info { "Creating ${missing.size} dynamic table(s): ${missing.joinToString { it.tableName }}" }
	SchemaUtils.create(*missing.toTypedArray())
	return missing
}
