package me.snoty.backend.wiring.flow.execution

import io.mockk.mockk
import me.snoty.backend.data.SqlIntermediateDataMapper
import me.snoty.backend.database.sql.testDatabaseProvider
import me.snoty.backend.test.IntermediateDataMapperRegistry
import me.snoty.backend.wiring.flow.FlowTable
import me.snoty.backend.wiring.flow.SqlFlowService
import kotlin.uuid.Uuid

class SqlFlowExecutionServiceTest : FlowExecutionServiceSpec({ Uuid.random().toHexDashString() }) {
    val db = testDatabaseProvider.getDatabase {}

    private val flowTable = FlowTable(json)
    private val flowExecutionTable = FlowExecutionTable(flowTable)
    override val flowService = SqlFlowService(
        db = db,
        nodeService = mockk(),
        flowTable = flowTable,
    )
    override val service = SqlFlowExecutionService(
        db = db,
        intermediateDataMapper = SqlIntermediateDataMapper(IntermediateDataMapperRegistry),
        flowTable = flowTable,
        flowExecutionTable = flowExecutionTable,
        flowExecutionLogTable = FlowExecutionLogTable(flowExecutionTable),
        flowExecutionDataTable = FlowExecutionDataTable(flowExecutionTable, json)
    )
}
