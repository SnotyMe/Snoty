package me.snoty.backend.wiring.flow.execution

import io.github.oshai.kotlinlogging.KotlinLogging
import io.github.oshai.kotlinlogging.slf4j.internal.Slf4jLogger
import io.github.oshai.kotlinlogging.slf4j.logger
import io.opentelemetry.api.trace.Span
import io.opentelemetry.extension.kotlin.asContextElement
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapConcat
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.slf4j.MDCContext
import me.snoty.backend.logging.KMDC
import me.snoty.backend.observability.setException
import me.snoty.backend.observability.subspan
import me.snoty.backend.scheduling.FlowTriggerReason
import me.snoty.backend.wiring.credential.CredentialServiceInternal
import me.snoty.backend.wiring.execution.FlowExecutionException
import me.snoty.backend.wiring.execution.FlowExecutionStatus
import me.snoty.backend.wiring.execution.NodeExecutionException
import me.snoty.backend.wiring.execution.unwrap
import me.snoty.backend.wiring.flow.FlowHandleContextImpl
import me.snoty.backend.wiring.flow.FlowRunner
import me.snoty.backend.wiring.node.NodeHandleContextImpl
import me.snoty.backend.wiring.node.registry.NodeRegistryInternal
import me.snoty.core.flow.WorkflowWithNodes
import me.snoty.core.node.NodeId
import me.snoty.extension.data.IntermediateDataMapperRegistry
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.NodeOutput
import me.snoty.extension.observability.APPENDER_LOG_LEVEL
import me.snoty.node.FlowNode
import me.snoty.node.Node
import org.koin.core.Koin
import org.koin.core.annotation.Single
import org.slf4j.Logger
import org.slf4j.event.Level

@Single
class FlowRunnerImpl(
	private val koin: Koin,
	private val nodeRegistry: NodeRegistryInternal,
	private val credentialService: CredentialServiceInternal,
	private val intermediateDataMapperRegistry: IntermediateDataMapperRegistry,
	private val flowTracing: FlowTracing,
	private val flowDataService: FlowDataService,
	private val flowExecutionService: FlowExecutionService,
	private val flowExecutionEventService: FlowExecutionEventService,
	private val flowErrorHandling: FlowErrorHandling,
) : FlowRunner {
	override suspend fun execute(
		rootSpan: Span,
		jobId: String,
		triggeredBy: FlowTriggerReason,
		logger: Logger,
		logLevel: Level,
		flow: WorkflowWithNodes,
		startNode: FlowNode,
		input: NodeInput,
	) {
		val kLogger = KotlinLogging.logger(logger)
		flowExecutionService.create(jobId, flow, triggeredBy)

		flowExecutionEventService.offer(
			FlowExecutionEvent.FlowStartedEvent(
				userId = flow.userId,
				flowId = flow.id,
				jobId = jobId,
				triggeredBy = triggeredBy,
			),
		)
		kLogger.info { "Running ${flow.name} (${flow.id.value})" }

		@Suppress("UNCHECKED_CAST")
		val executionContext = FlowExecutionContext(
			nodeMap = flow.nodes.associateBy { it.id },
			logger = kLogger as Slf4jLogger<Logger>,
			logLevel = logLevel,
			flowTracing = flowTracing,
		)

		executionContext.executeStartNode(rootSpan, startNode, input)
			.onCompletion {
				if (it != null) {
					logger.error("Flow failed: ${flowErrorHandling.getExceptionMessage(it)}")
				} else {
					logger.info("Flow completed.")
				}

				val status = if (it == null) FlowExecutionStatus.SUCCESS else FlowExecutionStatus.FAILED
				flowExecutionEventService.offer(
					FlowExecutionEvent.FlowEndedEvent(
						userId = flow.userId,
						flowId = flow.id,
						jobId = jobId,
						status = status,
					),
				)
				flowExecutionService.setExecutionStatus(
					jobId,
					status,
				)

				flowErrorHandling.handleFlowCompletion(it, flow)
			}
			.collect()
	}

	private fun FlowExecutionContext.executeStartNode(
		rootSpan: Span,
		node: FlowNode,
		input: NodeInput,
	) = with(flowTracing) {
		val subspan = rootSpan.subspan(flowTracing, traceName(node)) {
			setNodeAttributes(node, input)
		}

		executeImpl(subspan, node, input, visited = emptyList(), depth = 0)
			.flowOn(subspan.asContextElement() + MDCContext())
			.catch { nodeException ->
				val flowException = FlowExecutionException(nodeException)
				rootSpan.setException(flowException)
				throw flowException
			}
			.onCompletion {
				subspan.end()
			}
	}

	/**
	 * Executes the flow for the given node with the given input.
	 * Will end the span when the flow completes.
	 */
	private fun FlowExecutionContext.executeImpl(
		span: Span,
		node: FlowNode,
		input: NodeInput,
		visited: List<NodeId>,
		depth: Int,
	): Flow<Unit> {
		if (node.id in visited) {
			val referencingNodes = visited
				.filter { nodeMap[it]?.next?.contains(node.id) == true }
			logger.error { "Cycle detected at ${node.type.value} (${node.id.value}, referenced by $referencingNodes)" }
			return emptyFlow()
		}

		val nodeLogName = "${node.type.value} node \"${node.name}\" (${node.id.value})"

		val handler = nodeRegistry.lookupHandler(node.type)
			?: let {
				logger.error { "No handler found for $nodeLogName" }
				return emptyFlow()
			}

		val metadata = nodeRegistry.getMetadata(node.type)

		fun Node.executeNextNodes(input: NodeOutput) = node.next
			.asFlow()
			.mapNotNull { nextNodeId ->
				nodeMap[nextNodeId] ?: let {
					logger.error { "Next node $nextNodeId not found" }
					null
				}
			}
			.flatMapConcat { nextNode ->
				val subspan = span.subspan(flowTracing, traceName(nextNode)) {
					setNodeAttributes(nextNode, input)
				}
				executeImpl(subspan, nextNode, input, visited + node.id, depth + 1)
			}

		val flowContext = FlowHandleContextImpl(
			koin = koin,
			intermediateDataMapperRegistry = intermediateDataMapperRegistry,
			credentialService = credentialService,
			logger = logger.underlyingLogger,
		)

		KMDC.put(APPENDER_LOG_LEVEL, (node.properties.logLevel ?: logLevel).name)

		return flow {
			logger.debug { "Processing $nodeLogName with $input" }
			val nodeContext = NodeHandleContextImpl(
				flowContext = flowContext,
				node = node,
				input = input,
			)
			val data = context(nodeContext) { handler.process(node, input) }
			logger.debug { "Processed $nodeLogName" }
			if (metadata.stereotype.logOutput && node.next.isEmpty()) {
				logger.debug { "Node \"${node.name}\" (${node.id.value}) has no output nodes, would have emitted $data" }
			}
			flowDataService.record(node, data)

			emit(data)
		}
			.catch {
				// exception has already been handled
				// we rethrow to handle it again at the root
				if (it is NodeExecutionException) throw it
				val ex = it.unwrap()
				span.setException(ex)
				throw NodeExecutionException(node, ex)
			}
			.flowOn(span.asContextElement() + MDCContext())
			.flatMapConcat { output ->
				node.executeNextNodes(output) // current Node's output is the next Node's input
			}
			.onCompletion {
				span.end()
			}
	}
}
