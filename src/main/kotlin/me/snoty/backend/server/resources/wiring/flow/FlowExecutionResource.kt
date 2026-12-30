package me.snoty.backend.server.resources.wiring.flow

import io.ktor.http.HttpStatusCode
import io.ktor.openapi.jsonSchema
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.openapi.describe
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.server.sse.heartbeat
import io.ktor.server.sse.sse
import io.ktor.sse.ServerSentEvent
import kotlinx.coroutines.flow.filter
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import me.snoty.backend.utils.getUser
import me.snoty.backend.utils.hackyEncodeToString
import me.snoty.backend.wiring.execution.FlowExecution
import me.snoty.backend.wiring.execution.NodeDataEntryDto
import me.snoty.backend.wiring.flow.execution.FlowExecutionEvent
import me.snoty.backend.wiring.flow.execution.FlowExecutionEventService
import me.snoty.backend.wiring.flow.execution.FlowExecutionService
import me.snoty.core.node.NodeId
import me.snoty.extension.error.NotFoundException
import me.snoty.utils.http.respondStatus
import me.snoty.utils.orNull
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import org.koin.ktor.ext.get as getDependency

@Suppress("detekt:LongMethod") // it's fine, actually
fun Route.flowExecutionResource() = route("flow") {
	val flowExecutionService: FlowExecutionService = getDependency()
	val flowExecutionEventService: FlowExecutionEventService = getDependency()
	val json: Json = getDependency()

	route("{id}/executions") {
		get {
			val startFrom = call.queryParameters["startFrom"]?.orNull()
			val limit = call.queryParameters["limit"]?.toIntOrNull() ?: 10
			val flow = getPersonalFlowOrNull() ?: return@get
			val executions = flowExecutionService.query(flow, startFrom = startFrom, limit = limit)

			call.respond(executions)
		}.describe {
			responses {
				HttpStatusCode.OK {
					schema = jsonSchema<List<FlowExecution>>()
				}
			}
		}

		sse("sse") {
			val flow = getPersonalFlowOrNull() ?: return@sse

			heartbeat {
				period = 10.seconds
				event = ServerSentEvent("heartbeat")
			}
			val eventTypes = call.request.queryParameters["eventTypes"]?.split(",")?.map { it.trim() } ?: emptyList()

			flowExecutionEventService.provideFlowBus(flow)
				.filter { eventTypes.isEmpty() || it.eventType in eventTypes }
				.collect {
					send(
						data = json.encodeToString(it),
						event = it.eventType,
					)
				}
		}.describe {
			parameters {
				query("eventTypes") {
					schema = jsonSchema<List<String>>()
				}
			}

			responses {
				HttpStatusCode.OK {
					schema = jsonSchema<List<FlowExecutionEvent>>()
				}
			}
		}

		route("{executionId}") {
			get("data") {
				val flow = getPersonalFlowOrNull() ?: return@get
				val executionId = call.parameters["executionId"]!!

				call.respond(flowExecutionService.queryData(flow, executionId))
			}.describe {
				responses {
					HttpStatusCode.OK {
						schema = jsonSchema<List<NodeDataEntryDto>>()
					}
				}
			}
		}

		post("query-data") {
			@Serializable
			@SerialName("FlowExecutionsQueryDataRequest")
			data class QueryDataRequest(val nodeIds: Set<String>, val before: Instant? = null)

			val flow = getPersonalFlowOrNull() ?: return@post
			val request: QueryDataRequest = call.receive()

			val response = flowExecutionService.queryData(
				flow = flow,
				nodeIds = request.nodeIds.map(::NodeId).toSet(),
				before = request.before,
			) ?: return@post call.respondStatus(NotFoundException("No data found for this criteria"))

			call.respond(response)
		}
	}

	sse("executions/sse") {
		val user = call.getUser()

		heartbeat {
			period = 10.seconds
			event = ServerSentEvent("heartbeat")
		}

		flowExecutionEventService.provideUserBus(userId = user.id)
			.collect {
				send(
					data = json.hackyEncodeToString(it),
					event = it.eventType,
				)
			}
	}
}.describe {
	tag("flow")
}
