package me.snoty.backend.wiring.flow.execution

import kotlinx.coroutines.slf4j.MDCContext
import kotlinx.coroutines.withContext
import me.snoty.backend.logging.KMDC
import me.snoty.backend.scheduling.FlowTriggerReason
import me.snoty.backend.wiring.flow.FlowDispatcher
import me.snoty.backend.wiring.flow.FlowRunner
import me.snoty.backend.wiring.flow.FlowService
import me.snoty.core.flow.FlowId
import me.snoty.core.node.NodeId
import me.snoty.extension.data.NodeInput
import me.snoty.extension.observability.*
import org.koin.core.annotation.Single
import org.slf4j.Logger
import org.slf4j.event.Level

@Single
class FlowDispatcherImpl(
	private val flowService: FlowService,
	private val flowTracing: FlowTracing,
	private val flowRunner: FlowRunner,
) : FlowDispatcher {
	override suspend fun execute(
		jobId: String,
		triggeredBy: FlowTriggerReason,
		logger: Logger,
		logLevel: Level,
		flowId: FlowId,
		startNodeId: NodeId,
		input: NodeInput,
	) {
		KMDC.put(FLOW_ID, flowId.value)
		KMDC.put(NODE_ID, startNodeId.value)
		KMDC.put(JOB_ID, jobId)
		KMDC.put(APPENDER_LOG_LEVEL, logLevel.name)

		withContext(MDCContext()) {
			val flow = flowService.getWithNodes(userId = null, flowId = flowId) ?: let {
				logger.error("Flow not found: {}", flowId)
				return@withContext
			}

			KMDC.put(USER_ID, flow.userId.value)

			withContext(MDCContext()) {
				val startNode = flow.nodes.singleOrNull { it.id == startNodeId } ?: let {
					logger.error("Start Node not found: {} in Flow {}", startNodeId, flowId)
					return@withContext
				}

				if (startNode.properties.suspended == true) return@withContext

				val rootSpan = flowTracing.createRootSpan(jobId, flow)

				try {
					flowRunner.execute(
						rootSpan = rootSpan,
						jobId = jobId,
						triggeredBy = triggeredBy,
						logger = logger,
						logLevel = logLevel,
						startNode = startNode,
						flow = flow,
						input = input,
					)
				} finally {
					rootSpan.end()
				}
			}
		}
	}
}
