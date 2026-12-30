package me.snoty.backend.wiring.flow.execution

import ch.qos.logback.classic.Logger
import io.mockk.mockk
import io.opentelemetry.api.common.AttributeKey
import io.opentelemetry.api.trace.SpanId
import io.opentelemetry.semconv.ExceptionAttributes
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.slf4j.MDCContext
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.plus
import kotlinx.serialization.modules.polymorphic
import me.snoty.backend.logging.KMDC
import me.snoty.backend.logging.NodeLogAppender
import me.snoty.backend.scheduling.FlowTriggerReason
import me.snoty.backend.test.ExceptionHandler
import me.snoty.backend.test.GlobalMapHandler
import me.snoty.backend.test.IntermediateDataMapperRegistry
import me.snoty.backend.test.ProvidesEmptyHandler
import me.snoty.backend.test.ProvidesNonEmptyHandler
import me.snoty.backend.test.QuoteHandler
import me.snoty.backend.test.TYPE_EXCEPTION
import me.snoty.backend.test.TYPE_MAP
import me.snoty.backend.test.TYPE_PROVIDES_EMPTY
import me.snoty.backend.test.TYPE_PROVIDES_NONEMPTY
import me.snoty.backend.test.TYPE_QUOTE
import me.snoty.backend.test.TestCredentialService
import me.snoty.backend.test.TestFlowExecutionService
import me.snoty.backend.test.assertAny
import me.snoty.backend.test.createOpenTelemetry
import me.snoty.backend.test.node
import me.snoty.backend.test.nodeMetadata
import me.snoty.backend.test.testFeatureFlags
import me.snoty.backend.utils.snotyJson
import me.snoty.backend.wiring.execution.FlowExecutionException
import me.snoty.backend.wiring.flow.FlowFeatureFlags
import me.snoty.backend.wiring.flow.emitNode
import me.snoty.backend.wiring.flow.registerEmitHandler
import me.snoty.backend.wiring.flow.relationalFlow
import me.snoty.backend.wiring.node.registry.NodeRegistryImpl
import me.snoty.core.flow.WorkflowWithNodes
import me.snoty.extension.data.IntermediateData
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.impl.SimpleIntermediateData
import me.snoty.extension.observability.FLOW_ID
import me.snoty.extension.observability.JOB_ID
import me.snoty.node.EmptyNodeSettings
import me.snoty.node.NodeSettings
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.assertThrows
import org.koin.core.Koin
import org.slf4j.LoggerFactory
import org.slf4j.event.Level

@TestInstance(TestInstance.Lifecycle.PER_METHOD)
class FlowRunnerImplTest {

	@Serializable
	data object TestNodeSettings : NodeSettings

	private val json = snotyJson {
		serializersModule += SerializersModule {
			polymorphic(NodeSettings::class) {
				subclass(TestNodeSettings::class, TestNodeSettings.serializer())
				subclass(EmptyNodeSettings::class, EmptyNodeSettings.serializer())
			}
		}
	}

	private val mapHandler = GlobalMapHandler()
	private val providesNonEmptyHandler = ProvidesNonEmptyHandler()
	private val providesEmptyHandler = ProvidesEmptyHandler()
	private val nodeRegistry = NodeRegistryImpl().apply {
		registerHandler(nodeMetadata(name = TYPE_MAP), mapHandler)
		registerHandler(nodeMetadata(name = TYPE_QUOTE), QuoteHandler)
		registerHandler(nodeMetadata(name = TYPE_EXCEPTION), ExceptionHandler)
		registerHandler(nodeMetadata(name = TYPE_PROVIDES_NONEMPTY), providesNonEmptyHandler)
		registerHandler(nodeMetadata(name = TYPE_PROVIDES_EMPTY), providesEmptyHandler)
		registerEmitHandler()
	}
	private val otel = createOpenTelemetry()
	private val clientAndProvider = testFeatureFlags()
	private val featureFlags = FlowFeatureFlags(clientAndProvider.client)
	private val flagsProvider = clientAndProvider.provider
	private val tracing = FlowTracingImpl(json = json, openTelemetry = otel.openTelemetry, featureFlags = featureFlags)
	private val testFlowExecutionService = TestFlowExecutionService()
	private val testFlowExecutionEventService: FlowExecutionEventService = mockk(relaxed = true)
	private val runner = FlowRunnerImpl(
		Koin(),
		nodeRegistry,
		TestCredentialService,
		IntermediateDataMapperRegistry,
		tracing,
		mockk(relaxed = true),
		testFlowExecutionService,
		testFlowExecutionEventService,
		mockk(relaxed = true),
	)
	private val logger = (LoggerFactory.getLogger(FlowRunnerImplTest::class.java) as Logger).apply {
		val appender = NodeLogAppender(testFlowExecutionService, testFlowExecutionEventService)
		addAppender(appender)
		appender.start()
	}

	private suspend fun FlowRunnerImpl.executeStartNode(jobId: String, flow: WorkflowWithNodes, input: NodeInput) {
		// set in the scheduler
		KMDC.put(JOB_ID, jobId)
		KMDC.put(FLOW_ID, flow.id.value)
		withContext(MDCContext()) {
			val rootSpan = tracing.createRootSpan(jobId, flow)
			try {
				execute(rootSpan, jobId, FlowTriggerReason.Unknown, logger, Level.DEBUG, flow, flow.nodes.first(), input)
			} finally {
				rootSpan.end()
			}
		}
	}

	private val intermediateDataRaw = "test"
	private val intermediateData = SimpleIntermediateData(intermediateDataRaw)

	@Test
	fun `test basic`(): Unit = runBlocking {
		val node = node(TYPE_MAP)
		val emit = emitNode(node)
		val flow = relationalFlow(emit, node)
		val jobId = "basic"
		runner.executeStartNode(jobId, flow, listOf(intermediateData))
		assertEquals(listOf(intermediateData), mapHandler[node.id])
		val spans = otel.spanExporter.finishedSpanItems
			.sortedBy { it.startEpochNanos }

		assertEquals(3, spans.size)
		assertFalse(spans[0].name.contains(flow.id.value))
		assertEquals(tracing.traceName(emit), spans[1].name)
		assertEquals(tracing.traceName(node), spans[2].name)
		assertAny(spans) {
			it.attributes.get(JOB_ID) == jobId
		}
	}

	@Test
	fun `test basic withQuote`(): Unit = runBlocking {
		val map = node(TYPE_MAP)
		val processor = node(TYPE_QUOTE, next = listOf(map))
		val emit = emitNode(processor)
		val flow = relationalFlow(emit, processor, map)

		runner.executeStartNode("basic withQuote", flow, listOf(intermediateData))
		assertEquals("'test'", mapHandler[map.id]?.single()?.value)

		val spans = otel.spanExporter.finishedSpanItems
		assertEquals(4, spans.size)
		assertAny(spans) { it.name.contains(tracing.traceName(emit)) }
		assertAny(spans) { it.name.contains(tracing.traceName(processor)) }
		assertAny(spans) { it.name.contains(tracing.traceName(map)) }
	}

	@Test
	fun `test traces config attribute`() = runBlocking {
		val config = TestNodeSettings
		val node = node(TYPE_MAP, settings = config)
		val emit = emitNode(node)
		val flow = relationalFlow(emit, node)

		suspend fun verifyTrace(flow: WorkflowWithNodes, input: IntermediateData, withConfig: Boolean) {
			runner.executeStartNode("traces config attribute", flow, listOf(input))
			assertEquals(input, mapHandler[node.id]?.single())
			val spans = otel.spanExporter.finishedSpanItems
				.sortedBy { it.startEpochNanos }

			assertEquals(3, spans.size)
			// root node
			assertFalse(spans[0].name.contains(flow.id.value))
			assertEquals(tracing.traceName(emit), spans[1].name)
			// execution node (the one with an actual config)
			assertEquals(tracing.traceName(node), spans[2].name)
			val configAttribute = spans[2].attributes.get(AttributeKey.stringKey("config"))
			if (withConfig) {
				assertNotNull(configAttribute)
				assertEquals(configAttribute, json.encodeToString(node.settings))
			} else {
				assertNull(configAttribute)
			}
			otel.spanExporter.reset()
		}

		flagsProvider.setFlagValue(featureFlags::traceConfig, false)
		verifyTrace(flow, intermediateData, withConfig = false)
		flagsProvider.setFlagValue(featureFlags::traceConfig, true)
		verifyTrace(flow, intermediateData, withConfig = true)
	}

	@Test
	fun `test traces exception attributes`() = runBlocking {
		val exNode = node(TYPE_EXCEPTION)
		val mapNode = node(TYPE_QUOTE, next = listOf(exNode))
		val emit = emitNode(mapNode)
		val flow = relationalFlow(emit, mapNode, exNode)

		assertThrows<FlowExecutionException> {
			runner.executeStartNode("traces exception attributes", flow, listOf(intermediateData))
		}
		assertNull(mapHandler[exNode.id])
		val spans = otel.spanExporter.finishedSpanItems
		assertEquals(4, spans.size)
		val flowSpan = assertAny(spans) {
			it.name == "Flow"
		}
		assertEquals(SpanId.getInvalid(), flowSpan.parentSpanId)
		assertNull(flowSpan.attributes.get(AttributeKey.stringKey("node.id")))
		assertEquals(flow.id.value, flowSpan.attributes.get(AttributeKey.stringKey("flow.id")))

		val emitSpan = assertAny(spans) { it.name.contains(tracing.traceName(emit)) }
		assertEquals(flowSpan.spanId, emitSpan.parentSpanId)

		val mapSpan = assertAny(spans) { it.name.contains(tracing.traceName(mapNode)) }
		assertEquals(emitSpan.spanId, mapSpan.parentSpanId)

		val exceptionSpan = assertAny(spans) { it.name.contains(tracing.traceName(exNode)) }
		assertEquals(mapSpan.spanId, exceptionSpan.parentSpanId)
		assertEquals(1, flowSpan.totalRecordedEvents)
		assertEquals(1, exceptionSpan.totalRecordedEvents)

		val exceptionEvent = exceptionSpan.events[0]
		assertEquals("exception", exceptionEvent.name)
		assertNotNull(exceptionEvent.attributes.get(ExceptionAttributes.EXCEPTION_TYPE))
		assertEquals(
			ExceptionHandler.exception::class.qualifiedName,
			exceptionEvent.attributes.get(ExceptionAttributes.EXCEPTION_TYPE),
		)
		assertNotNull(exceptionEvent.attributes.get(ExceptionAttributes.EXCEPTION_MESSAGE))

		val rootExceptionEvent = flowSpan.events[0]
		assertEquals("exception", rootExceptionEvent.name)
		assertNotNull(rootExceptionEvent.attributes.get(ExceptionAttributes.EXCEPTION_TYPE))
		assertEquals(
			FlowExecutionException::class.qualifiedName,
			rootExceptionEvent.attributes.get(ExceptionAttributes.EXCEPTION_TYPE),
		)
		assertNotNull(rootExceptionEvent.attributes.get(ExceptionAttributes.EXCEPTION_MESSAGE))
	}

	@Test
	fun `test receive empty input transitively`() = runBlocking {
		val nodex = node(TYPE_PROVIDES_NONEMPTY)
		val nodex1 = node(TYPE_QUOTE, next = listOf(nodex))
		val nodex2 = node(TYPE_PROVIDES_NONEMPTY, next = listOf(nodex1))
		val nodex3 = node(TYPE_PROVIDES_EMPTY, next = listOf(nodex2))
		val emit = emitNode(nodex3)

		val flow = relationalFlow(emit, nodex3, nodex2, nodex1, nodex)
		println(flow.nodes.joinToString("\n") { "${it.id}: ${it.type.value}" })

		runner.executeStartNode("receive empty input transitively", flow, emptyList())

		assertTrue(nodex3.id in providesEmptyHandler)
		assertTrue(nodex2.id in providesNonEmptyHandler)
		assertEquals(emptyList<SimpleIntermediateData>(), providesNonEmptyHandler[nodex2.id])
		assertEquals(
			listOf(SimpleIntermediateData("'${ProvidesNonEmptyHandler.OUTPUT}'")),
			providesNonEmptyHandler[nodex.id],
		)
	}
}
