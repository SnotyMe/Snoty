package me.snoty.backend.database.sql.migrations

import me.snoty.backend.hooks.impl.PreBusinessStartupHook
import org.koin.core.Koin
import org.koin.core.annotation.Single

@Single
class SqlMigrationHook : PreBusinessStartupHook {
	override suspend fun invoke(data: Koin) {
		data.get<SqlMigrator>().migrate()
	}
}
