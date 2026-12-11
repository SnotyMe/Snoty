package me.snoty.backend.server.resources.wiring.node

import io.ktor.server.request.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable
import me.snoty.backend.errors.ServiceResult
import me.snoty.backend.errors.respondServiceResult
import me.snoty.backend.utils.getUser
import me.snoty.backend.utils.http.nodeNotFound
import me.snoty.backend.wiring.node.NodeServiceInternal
import me.snoty.core.node.NodeId
import me.snoty.node.Node

@Serializable
data class ConnectionRequest(val from: NodeId, val to: NodeId)

fun Route.connectionRoute(
	nodeService: NodeServiceInternal,
	name: String,
	action: suspend (from: Node, to: Node) -> ServiceResult,
) = put(name) {
	val user = call.getUser()

	val (requestedFrom, requestedTo) = call.receive<ConnectionRequest>()
	val fromNode = nodeService.get(user.id, requestedFrom) ?: return@put call.nodeNotFound(requestedFrom)
	val toNode = nodeService.get(user.id, requestedTo) ?: return@put call.nodeNotFound(requestedTo)

	val result = action(fromNode, toNode)

	call.respondServiceResult(result)
}

fun Route.nodeConnectionRoutes(nodeService: NodeServiceInternal) {
	connectionRoute(nodeService, "connect", nodeService::connect)
	connectionRoute(nodeService, "disconnect", nodeService::disconnect)
}
