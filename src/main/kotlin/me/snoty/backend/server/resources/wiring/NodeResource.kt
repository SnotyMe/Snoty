package me.snoty.backend.server.resources.wiring

import io.ktor.server.routing.*
import io.ktor.server.routing.openapi.*
import me.snoty.backend.server.resources.wiring.node.*
import me.snoty.backend.wiring.flow.FlowService
import me.snoty.backend.wiring.node.NodeServiceInternal
import org.koin.ktor.ext.get

fun Route.nodeResource() = route("node") {
	val flowService: FlowService = get()
	val nodeService: NodeServiceInternal = get()

	nodeCreate(flowService, nodeService)
	nodeDelete(nodeService)

	nodeConnectionRoutes(nodeService)

	nodeUpdate(nodeService)

	nodeTrigger(get(), get())
}.describe {
	tag("node")
}
