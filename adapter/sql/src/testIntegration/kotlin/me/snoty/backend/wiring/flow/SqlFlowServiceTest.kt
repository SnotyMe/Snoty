package me.snoty.backend.wiring.flow

import me.snoty.backend.database.sql.testDatabaseProvider
import me.snoty.backend.utils.snotyJson
import me.snoty.backend.wiring.node.NodeConnectionTable
import me.snoty.backend.wiring.node.NodeService
import me.snoty.backend.wiring.node.NodeTable
import me.snoty.backend.wiring.node.SqlNodeService
import me.snoty.core.flow.FlowId
import kotlin.uuid.Uuid

class SqlFlowServiceTest : FlowServiceSpec({ FlowId(Uuid.random().toString()) }) {
	private val db = testDatabaseProvider.getDatabase {}

	private val json = snotyJson {}
	private val flowTable = FlowTable(json)
	val nodeTable = NodeTable(flowTable, json)
	val nodeConnectionTable = NodeConnectionTable(nodeTable)

	override val nodeService: NodeService = SqlNodeService(
		db = db,
		json = json,
		nodeRegistry = nodeRegistry,
		nodeTable = nodeTable,
		nodeConnectionTable = nodeConnectionTable,
	)
	override val service: FlowService = SqlFlowService(db, nodeService, flowTable)
}
