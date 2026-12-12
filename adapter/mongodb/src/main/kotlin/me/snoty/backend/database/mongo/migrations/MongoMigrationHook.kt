package me.snoty.backend.database.mongo.migrations

import me.snoty.backend.hooks.impl.PreBusinessStartupHook
import org.koin.core.Koin
import org.koin.core.annotation.Single

@Single
class MongoMigrationHook : PreBusinessStartupHook {
	override suspend fun invoke(data: Koin) {
		data.get<MongoMigrator>().migrate()
	}
}
