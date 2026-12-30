package me.snoty.backend.database.sql.utils

import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.ColumnType
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.statements.api.RowApi
import org.jetbrains.exposed.v1.core.vendors.SQLiteDialect
import org.jetbrains.exposed.v1.core.vendors.currentDialect
import java.time.OffsetDateTime
import java.time.ZoneOffset
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.time.toJavaInstant
import kotlin.time.toKotlinInstant

/**
 * Only ever use this timestamp column type.
 *
 * Difference to the upstream [timestamp][org.jetbrains.exposed.v1.datetime.timestamp]:
 *   - doesn't convert to local time zone - stores Instant as-is
 *   - uses unix-time INT
 */
class UtcTimestampColumnType : ColumnType<Instant>() {
	override fun sqlType() = "TIMESTAMPTZ"

	override fun notNullValueToDB(value: Instant): Any = when (currentDialect) {
		is SQLiteDialect -> value.toEpochMilliseconds()
		else -> value.toJavaInstant().atOffset(ZoneOffset.UTC)
	}

	override fun readObject(rs: RowApi, index: Int): Any? = when (currentDialect) {
		is SQLiteDialect -> super.readObject(rs, index)
		else -> rs.getObject(index, OffsetDateTime::class.java, this)
	}

	override fun valueFromDB(value: Any): Instant = when (value) {
		is Instant -> value
		is Number -> Instant.fromEpochMilliseconds(value.toLong())
		is OffsetDateTime -> value.toInstant().toKotlinInstant()
		else -> error("Unexpected ${value::class} for ${this::class.simpleName}")
	}

	override fun nonNullValueToString(value: Instant): String = when (currentDialect) {
		is SQLiteDialect -> value.toEpochMilliseconds().toString()
		else -> "'$value'::timestamptz"
	}
}

fun Table.utcTimestamp(
	name: String,
	defaultNow: Boolean = false,
): Column<Instant> = registerColumn(name, UtcTimestampColumnType())
	.let {
		if (defaultNow) it.clientDefault { Clock.System.now() }
		else it
	}
