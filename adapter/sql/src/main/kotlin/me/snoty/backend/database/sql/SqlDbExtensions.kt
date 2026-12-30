package me.snoty.backend.database.sql

import me.snoty.core.node.NodeType
import me.snoty.utils.quoted
import me.snoty.utils.unquoted
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Table

fun NodeType.sqlTableName(suffixName: String) =
	"nodes_${value}_$suffixName".quoted()

fun Table.pkName(vararg column: Column<*>) =
	pkName(column.joinToString("_") { it.name })

fun Table.pkName(suffix: String) =
	"\"pk_${tableName.unquoted()}_$suffix\""

@Suppress("FunctionName")
fun Table.SanitizedPrimaryKey(column: Column<*>, vararg columns: Column<*>) =
	PrimaryKey(column, *columns, name = pkName(column, *columns))
