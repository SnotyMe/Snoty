package me.snoty.backend.database.sql.migrations.impl

import org.flywaydb.core.api.migration.BaseJavaMigration
import org.flywaydb.core.api.migration.Context
import org.koin.core.annotation.Single

/**
 * No-op - kept so Flyway can resolve it and doesn't break for existing DBs
 *
 * Entity state tables are now created on every startup by [DynamicTableManager][me.snoty.backend.database.sql.migrations.DynamicTableManager]
 */
@Single
@Suppress("ClassName")
class `V0_2_0_1772393550__node-persistence` : BaseJavaMigration() {
	override fun migrate(context: Context) = Unit
}
