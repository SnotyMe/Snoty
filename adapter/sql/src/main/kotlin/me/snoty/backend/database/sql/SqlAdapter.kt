package me.snoty.backend.database.sql

import com.zaxxer.hikari.HikariDataSource
import me.snoty.backend.adapter.Adapter
import me.snoty.backend.config.*
import me.snoty.backend.database.DatabaseAdapter
import me.snoty.extension.injection.DiModule
import me.snoty.utils.config.addProperties
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

const val SQL_ADAPTER_TYPE = "sql"
const val CONFIG_KEY = "${DatabaseAdapter.CONFIG_GROUP}.${SQL_ADAPTER_TYPE}"

@Module
@ComponentScan("me.snoty.backend")
object SqlKoinModule

@Single
class SqlAdapter : DatabaseAdapter {
	override val supportedTypes: List<String> = listOf(SQL_ADAPTER_TYPE, "postgres")
	override val koinModule: DiModule = SqlKoinModule.module()

	override fun autoconfigure(event: Adapter.OnAutoconfigure) {
		event.configLoaderBuilder.addProperties(
			// default to SQL w/ SQLite
			"${DatabaseAdapter.CONFIG_GROUP}.adapter" to supportedTypes.first(),
		)
	}
}

/**
 * Workaround because hoplite "can only decode into data classes"
 */
data class SqlConfigWrapper(
	val sql: HikariDataSource,
)
