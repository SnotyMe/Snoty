package me.snoty.backend.database.sql

import com.p6spy.engine.spy.P6DataSource
import com.sksamuel.hoplite.ConfigAlias
import com.sksamuel.hoplite.ConfigLoaderBuilder
import com.sksamuel.hoplite.Masked
import io.opentelemetry.api.OpenTelemetry
import io.opentelemetry.instrumentation.jdbc.datasource.JdbcTelemetry
import me.snoty.backend.database.DatabaseAdapter
import me.snoty.extension.config.ConfigLoader
import me.snoty.extension.config.Environment
import me.snoty.extension.config.load
import me.snoty.utils.config.addProperties
import me.snoty.utils.config.loadContainerConfig
import org.jetbrains.exposed.v1.jdbc.Database
import org.koin.core.annotation.Single
import org.sqlite.SQLiteConfig
import javax.sql.DataSource
import kotlin.time.Duration.Companion.seconds

@Single
fun provideDatabase(dataSource: DataSource) = Database.connect(dataSource)

@Single
fun provideDataSource(environment: Environment, configLoader: ConfigLoader, openTelemetry: OpenTelemetry): DataSource =
	configLoader.load<SqlConfigWrapper>(DatabaseAdapter.CONFIG_GROUP) {
		autoconfigForSql(configLoader)
		defaultConfig()
	}
		.sql
		.let {
			JdbcTelemetry
				.create(openTelemetry)
				.wrap(it)
		}
		.let {
			when {
				environment.isDev() -> P6DataSource(it)
				else -> it
			}
		}

fun ConfigLoaderBuilder.defaultConfig() = addProperties(
	mapOf(
		"${CONFIG_KEY}.leakDetectionThreshold" to 10.seconds.inWholeMilliseconds,
		"${CONFIG_KEY}.schema" to DEFAULT_SCHEMA,
	),
)

/**
 * Configuration that resembles the environment variables for the PostgreSQL container.
 * The same .env file can be used for the postgres container and the application.
 * This reduces the risk of configuration drift between the two.
 */
data class PostgresContainerConfig(
	@ConfigAlias("POSTGRES_USER")
	val user: String,
	@ConfigAlias("POSTGRES_PASSWORD")
	val password: Masked,
	@ConfigAlias("POSTGRES_DB")
	val db: String,
	@ConfigAlias("POSTGRES_PORT")
	val port: Int = 5432,
)

data class SqlPresetConfigWrapper(
	val database: SqlPresetConfig,
)

sealed class SqlPresetConfig {
	data object Postgres : SqlPresetConfig()

	data class SQLite(
		val location: SQLiteLocation = SQLiteLocation.Memory,
		val settings: Map<String, String> = emptyMap(),
	) : SqlPresetConfig() {
		sealed class SQLiteLocation(val jdbcValue: String) {
			object Memory : SQLiteLocation("file:/snoty?vfs=memdb")
			class File(path: String = "./data/database.db") : SQLiteLocation(path)
		}
	}
}

fun ConfigLoaderBuilder.autoconfigForSql(configLoader: ConfigLoader) {
	val presetConfig: SqlPresetConfig = configLoader
		.load<SqlPresetConfigWrapper>(null) {
			addProperties(
				mapOf(
					"${DatabaseAdapter.CONFIG_GROUP}.type" to SqlPresetConfig.SQLite::class.simpleName,
				),
			)
		}
		.database

	when (presetConfig) {
		is SqlPresetConfig.SQLite -> {
			val settings = buildMap {
				put("foreign_keys", "true")
				put("transaction_mode", SQLiteConfig.TransactionMode.IMMEDIATE)
				put("busy_timeout", "10000")

				putAll(presetConfig.settings)
			}
			addProperties(
				mapOf(
					"${CONFIG_KEY}.jdbcUrl" to "jdbc:sqlite:${presetConfig.location.jdbcValue}",
					"${CONFIG_KEY}.schema" to "", // SQLite doesn't support schemas
					*settings.entries.map {
						"${CONFIG_KEY}.dataSource.${it.key}" to it.value
					}.toTypedArray(),
				),
			)
		}

		is SqlPresetConfig.Postgres -> {
			loadContainerConfig<PostgresContainerConfig>("database").map {
				addProperties(
					mapOf(
						"${CONFIG_KEY}.username" to it.user,
						"${CONFIG_KEY}.password" to it.password.value,
						"${CONFIG_KEY}.jdbcUrl" to "jdbc:postgresql://localhost:${it.port}/${it.db}",
					),
				)
			}
		}
	}
}
