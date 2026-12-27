package me.snoty.backend.wiring.flow

import io.opentelemetry.api.trace.Span
import me.snoty.backend.scheduling.FlowTriggerReason
import me.snoty.core.flow.WorkflowWithNodes
import me.snoty.extension.data.NodeInput
import me.snoty.node.FlowNode
import org.slf4j.Logger
import org.slf4j.event.Level

fun interface FlowRunner {
	suspend fun execute(
		rootSpan: Span,
		jobId: String,
		triggeredBy: FlowTriggerReason,
		logger: Logger,
		logLevel: Level,
		flow: WorkflowWithNodes,
		startNode: FlowNode,
		input: NodeInput,
	)
}
