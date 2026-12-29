package me.snoty.backend.wiring.flow.execution

import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import me.snoty.backend.database.sql.utils.UuidTable
import me.snoty.backend.database.sql.utils.nodeId
import me.snoty.backend.database.sql.utils.utcTimestamp
import me.snoty.backend.wiring.execution.NodeDataEntryDto
import me.snoty.backend.wiring.node.NodeTable
import org.bson.Document
import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.json.json
import org.koin.core.annotation.Single

@Single(binds = [Table::class])
class FlowExecutionDataTable(
	nodeTable: NodeTable,
	flowExecutionTable: FlowExecutionTable,
	json: Json,
) : UuidTable("flowexecutiondata") {
	val executionId = reference("execution_id", flowExecutionTable.id, onDelete = ReferenceOption.CASCADE)
		.index("${tableName}_execution_id")

	val timestamp = utcTimestamp("timestamp")
	val node = nodeId("node")
		.references(nodeTable.id, onDelete = ReferenceOption.CASCADE)

	val data = json<List<Document>>(
		name = "data",
		jsonConfig = json,
		kSerializer = json.serializersModule.serializer<List<Document>>(),
	)
}

fun ResultRow.toNodeDataEntryDto(flowExecutionDataTable: FlowExecutionDataTable) = NodeDataEntryDto(
	timestamp = this[flowExecutionDataTable.timestamp],
	node = this[flowExecutionDataTable.node],
	data = this[flowExecutionDataTable.data],
)
