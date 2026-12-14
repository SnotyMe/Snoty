package me.snoty.backend.wiring.flow.execution

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.modules.plus
import me.snoty.backend.scheduling.FlowTriggerReason
import me.snoty.backend.test.*
import me.snoty.backend.utils.bson.provideDocumentModuleProvider
import me.snoty.backend.utils.snotyJson
import me.snoty.backend.wiring.execution.NodeDataEntry
import me.snoty.backend.wiring.execution.NodeDataEntryDto
import me.snoty.backend.wiring.flow.FlowService
import me.snoty.backend.wiring.node.NodeServiceInternal
import me.snoty.core.flow.Workflow
import me.snoty.core.flow.WorkflowSettings
import me.snoty.core.user.UserId
import me.snoty.extension.data.impl.BsonIntermediateData
import org.bson.Document
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

private fun NodeDataEntry.toDto(data: List<Document>) = NodeDataEntryDto(
    timestamp = timestamp,
    node = node,
    previousNode = previousNode,
    data = data,
)

abstract class FlowExecutionServiceSpec(private val makeId: () -> String) {
    val json = snotyJson {
        serializersModule += provideDocumentModuleProvider(TestCodecRegistry)
    }

    protected abstract val nodeService: NodeServiceInternal
    protected abstract val flowService: FlowService
    protected abstract val service: FlowExecutionService

    private suspend fun initializeExecution(): Pair<Workflow, String> {
        val flow = flowService.create(UserId(makeId()), "Test", WorkflowSettings())

        val jobId = randomString()

        service.create(jobId, flow, FlowTriggerReason.Manual)

        return flow to jobId
    }

    @Test
    fun testRoundtrip() = runBlocking {
        val (flow, executionId) = initializeExecution()

        val emitNode = nodeService.create(
            flow = flow,
            type = TYPE_PROVIDES_EMPTY,
        )
        val processorNode = nodeService.create(
            flow = flow,
            type = TYPE_MAP,
        )

        val bsonMapper = IntermediateDataMapperRegistry[BsonIntermediateData::class]

        val baseTimestamp = Instant.parse("2026-12-13T15:00:00Z")

        val originalData = listOf(Document(
            "key", "originalValue"
        ))
        val entry = NodeDataEntry(
            timestamp = baseTimestamp,
            node = emitNode.id,
            previousNode = null,
            data = originalData.map(bsonMapper::serialize)
        )
        service.record(executionId, entry)

        val mappedData = listOf(Document(
            "key", "mappedValue"
        ))
        val entry2 = NodeDataEntry(
            timestamp = baseTimestamp + 10.seconds,
            node = processorNode.id,
            previousNode = emitNode.id,
            data = mappedData.map(bsonMapper::serialize)
        )
        service.record(executionId, entry2)

        val queried = service.queryData(flow, executionId).toList()
        val expected = listOf(
            entry.toDto(originalData),
            entry2.toDto(mappedData)
        )
        assert(expected == queried)
    }
}
