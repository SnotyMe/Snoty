package me.snoty.node.routing

import io.ktor.http.HttpMethod
import io.ktor.server.routing.RoutingContext
import me.snoty.core.node.NodeType
import me.snoty.extension.config.Config

interface NodeHandlerRouteFactory {
	operator fun invoke(
		route: String,
		method: HttpMethod,
		authenticated: Boolean = true,
		block: suspend RoutingContext.() -> Unit,
	)
}

fun buildHandlerNodeApiUrl(config: Config, type: NodeType, route: String) =
	"${config.publicHost}/nodeapi/${type.value}/$route"
