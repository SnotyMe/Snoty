package me.snoty.backend.scheduling.jobrunr

import me.snoty.backend.database.sql.schema
import org.jetbrains.exposed.v1.core.vendors.PostgreSQLDialect
import org.jetbrains.exposed.v1.core.vendors.SQLiteDialect
import org.jetbrains.exposed.v1.jdbc.Database
import org.jobrunr.jobs.states.StateName
import org.jobrunr.storage.StorageException
import org.jobrunr.storage.StorageProvider
import org.jobrunr.storage.StorageProviderUtils
import org.jobrunr.storage.StorageProviderUtils.Jobs.FIELD_RECURRING_JOB_ID
import org.jobrunr.storage.sql.common.DatabaseCreator
import org.jobrunr.storage.sql.common.JobTable
import org.jobrunr.storage.sql.postgres.PostgresStorageProvider
import org.jobrunr.storage.sql.sqlite.SqLiteStorageProvider
import org.koin.core.annotation.Single
import java.sql.SQLException
import javax.sql.DataSource

@Single(binds = [SnotyJobRunrStorageProvider::class, StorageProvider::class])
fun provideStorageProvider(
	database: Database,
	dataSource: DataSource,
): SnotyJobRunrStorageProvider = when (database.dialect) {
	is PostgreSQLDialect -> PostgresSqlJobRunrStorageProvider(dataSource)
	is SQLiteDialect -> SqLiteSqlJobRunrStorageProvider(dataSource)
	else -> throw UnsupportedOperationException("Unsupported database dialect ${database.dialect}")
}

class PostgresSqlJobRunrStorageProvider(dataSource: DataSource) :
	PostgresStorageProvider(
		/* dataSource = */ dataSource,
		/* tablePrefix = */ "${dataSource.schema}.",
		// explicit creation & validation after Flyway initialization
		/* databaseOptions = */ StorageProviderUtils.DatabaseOptions.NO_VALIDATE,
	),
	SnotyJobRunrStorageProvider {
	/**
	 * Has to be overridden as `getClass` erroneously returns [PostgresSqlJobRunrStorageProvider]
	 */
	override fun getDatabaseCreator() =
		DatabaseCreator(dataSource, tablePrefix, PostgresStorageProvider::class.java)

	override fun recurringJobExists(recurringJobId: String, vararg states: StateName): Boolean {
		try {
			dataSource.connection.use { conn ->
				return jobTable(conn).recurringJobExists(recurringJobId, *states)
			}
		} catch (e: SQLException) {
			throw StorageException(e)
		}
	}
}

class SqLiteSqlJobRunrStorageProvider(dataSource: DataSource) :
	SqLiteStorageProvider(
		/* dataSource = */ dataSource,
		// explicit creation & validation after Flyway initialization
		/* databaseOptions = */ StorageProviderUtils.DatabaseOptions.NO_VALIDATE,
	),
	SnotyJobRunrStorageProvider {
	/**
	 * Has to be overridden as `getClass` erroneously returns [SqLiteSqlJobRunrStorageProvider]
	 */
	override fun getDatabaseCreator() =
		DatabaseCreator(dataSource, tablePrefix, SqLiteStorageProvider::class.java)

	override fun recurringJobExists(recurringJobId: String, vararg states: StateName): Boolean {
		try {
			dataSource.connection.use { conn ->
				return jobTable(conn).recurringJobExists(recurringJobId, *states)
			}
		} catch (e: SQLException) {
			throw StorageException(e)
		}
	}
}

private fun JobTable.recurringJobExists(recurringJobId: String, vararg states: StateName): Boolean {
	if (states.isEmpty()) {
		return with(FIELD_RECURRING_JOB_ID, recurringJobId)
			.selectExists("from jobrunr_jobs where recurringJobId = :recurringJobId")
	}

	return with(FIELD_RECURRING_JOB_ID, recurringJobId)
		.selectExists(
			"from jobrunr_jobs where state in ("
				+ states.joinToString(separator = ",") { "'${it.name}'" }
				+ ") AND recurringJobId = :recurringJobId",
		)
}
