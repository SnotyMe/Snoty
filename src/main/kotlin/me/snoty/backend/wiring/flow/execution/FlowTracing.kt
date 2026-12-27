package me.snoty.backend.wiring.flow.execution

import io.opentelemetry.api.OpenTelemetry
import io.opentelemetry.api.trace.Span
import io.opentelemetry.api.trace.SpanBuilder
import io.opentelemetry.api.trace.Tracer
import kotlinx.serialization.json.Json
import me.snoty.backend.logging.KMDC
import me.snoty.backend.observability.getTracer
import me.snoty.backend.wiring.flow.FlowFeatureFlags
import me.snoty.backend.wiring.flow.FlowRunner
import me.snoty.core.flow.Workflow
import me.snoty.extension.data.NodeInput
import me.snoty.extension.observability.FLOW_ID
import me.snoty.extension.observability.JOB_ID
import me.snoty.extension.observability.NODE_ID
import me.snoty.extension.observability.USER_ID
import me.snoty.node.Node
import me.snoty.node.NodeWithSettings
import org.koin.core.annotation.Single

interface FlowTracing : Tracer {
	fun createRootSpan(jobId: String, workflow: Workflow): Span
	fun SpanBuilder.setNodeAttributes(node: NodeWithSettings, input: NodeInput?): SpanBuilder
	fun traceName(node: Node): String
}

@Single(binds = [FlowTracing::class])
class FlowTracingImpl(
	private val json: Json,
	private val featureFlags: FlowFeatureFlags,
	openTelemetry: OpenTelemetry,
) : FlowTracing, Tracer by openTelemetry.getTracer(FlowRunner::class) {
	override fun createRootSpan(jobId: String, workflow: Workflow): Span {
		val rootSpan = spanBuilder("Flow")
			.setAttribute(JOB_ID, jobId)
			.setAttribute(FLOW_ID, workflow.id.value)
			.setAttribute(USER_ID, workflow.userId.value)
			.startSpan()

		return rootSpan
	}

	override fun SpanBuilder.setNodeAttributes(node: NodeWithSettings, input: NodeInput?) = apply {
		setAttribute(NODE_ID, node.id.value)
		KMDC.put(NODE_ID, node.id.value)
		setAttribute("node.type", node.type.value)

		if (featureFlags.traceConfig) {
			setAttribute("config", json.encodeToString(node.settings))
		}
		if (input != null && featureFlags.traceInput) {
			setAttribute("input", input.toString())
		}
	}

	override fun traceName(node: Node) =
		"Node ${node.type.value}"
}
