package me.snoty.backend.wiring.flow

import me.snoty.backend.scheduling.FlowTriggerReason
import me.snoty.core.flow.FlowId
import me.snoty.core.node.NodeId
import me.snoty.extension.data.NodeInput
import org.slf4j.Logger
import org.slf4j.event.Level

interface FlowDispatcher {
	suspend fun execute(
		jobId: String,
		triggeredBy: FlowTriggerReason,
		logger: Logger,
		logLevel: Level,
		flowId: FlowId,
		startNodeId: NodeId,
		input: NodeInput,
	)
}
