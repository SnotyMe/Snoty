package me.snoty.backend.wiring.flow.execution

import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import me.snoty.backend.database.sql.utils.UuidTable
import me.snoty.backend.database.sql.utils.nodeId
import me.snoty.backend.database.sql.utils.utcTimestamp
import org.bson.Document
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.json.json
import org.koin.core.annotation.Single

@Single(binds = [Table::class])
class FlowExecutionDataTable(
	flowExecutionTable: FlowExecutionTable,
	json: Json,
) : UuidTable("flowexecutiondata") {
	val executionId = reference("execution_id", flowExecutionTable.id)

	val timestamp = utcTimestamp("timestamp")
	val node = nodeId("node")
	val previousNode = nodeId("previous_node").nullable()

	val data = json<List<Document>>(
		name = "data",
		jsonConfig = json,
		kSerializer = json.serializersModule.serializer<List<Document>>(),
	)
}
