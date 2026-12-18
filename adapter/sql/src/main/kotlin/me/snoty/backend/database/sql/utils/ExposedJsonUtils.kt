package me.snoty.backend.database.sql.utils

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.ColumnType
import org.jetbrains.exposed.v1.core.CustomLongFunction
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.vendors.H2Dialect
import org.jetbrains.exposed.v1.core.vendors.PostgreSQLDialect
import org.jetbrains.exposed.v1.core.vendors.SQLiteDialect
import org.jetbrains.exposed.v1.core.vendors.currentDialect
import org.jetbrains.exposed.v1.json.JsonColumnType
import org.postgresql.util.PGobject


class RawJsonBColumnType<@Suppress("unused") T : Any> : ColumnType<String>() {
	override fun sqlType(): String = when (currentDialect) {
		is H2Dialect -> (currentDialect as H2Dialect).originalDataTypeProvider.jsonBType()
		else -> currentDialect.dataTypeProvider.jsonBType()
	}

	override fun valueFromDB(value: Any): String? = when {
		currentDialect is PostgreSQLDialect && value is PGobject -> value.value!!
		value is String -> value
		value is ByteArray -> value.decodeToString()
		else -> error("Unexpected value $value of type ${value::class.qualifiedName}")
	}

	override fun valueToDB(value: String?): Any? {
		if (value == null) return null
		return when (currentDialect) {
			is PostgreSQLDialect -> PGobject().apply {
				type = "jsonb"
				this.value = value
			}
			else -> value
		}
	}
}

fun <T : Any> Table.rawJsonb(
	name: String,
): Column<String> =
	registerColumn(name, RawJsonBColumnType<T>())

/**
 * Drop-in replacement for Exposed's `JsonBColumnType` that stores as text in SQLite.
 *
 * Since SQLite doesn't have native JSON(B), it would store it in a BLOB,
 * which Exposed cannot deal with in `RETURNING ...` queries.
 */
class JsonMaybeBColumnType<T : Any>(
	serialize: (T) -> String,
	deserialize: (String) -> T,
) : JsonColumnType<T>(serialize, deserialize) {
	override val usesBinaryFormat: Boolean
		get() = currentDialect !is SQLiteDialect
}

/** Use instead of `org.jetbrains.exposed.v1.json.jsonb`, see [JsonMaybeBColumnType]. */
inline fun <reified T : Any> Table.jsonMaybeB(
	name: String,
	jsonConfig: Json,
	kSerializer: KSerializer<T> = serializer<T>(),
): Column<T> = registerColumn(
	name,
	JsonMaybeBColumnType(
		serialize = { jsonConfig.encodeToString(kSerializer, it) },
		deserialize = { jsonConfig.decodeFromString(kSerializer, it) },
	),
)

fun <T : List<*>> Column<T>.jsonArrayLength() = CustomLongFunction("json_array_length", this)
