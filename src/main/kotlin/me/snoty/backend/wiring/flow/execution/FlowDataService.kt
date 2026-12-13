package me.snoty.backend.wiring.flow.execution

import me.snoty.backend.logging.KMDC
import me.snoty.backend.wiring.execution.NodeDataEntry
import me.snoty.extension.data.NodeOutput
import me.snoty.extension.observability.JOB_ID
import me.snoty.node.FlowNode
import me.snoty.node.Node
import org.koin.core.annotation.Single
import kotlin.time.Clock

@Single
class FlowDataService(
	private val flowExecutionService: FlowExecutionService,
) {
	suspend fun record(node: FlowNode, previousNode: Node?, data: NodeOutput) {
		val jobId = KMDC.get(JOB_ID) ?: error("No Job ID in MDC")
		// TODO: dispatch to coroutine
		val entry = NodeDataEntry(
			timestamp = Clock.System.now(),
			node = node.id,
			previousNode = previousNode?.id,
			data = data,
		)
		flowExecutionService.record(jobId, entry)
	}
}
