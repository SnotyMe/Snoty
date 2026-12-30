package me.snoty.node.routing

import io.ktor.http.HttpMethod
import io.ktor.server.routing.RoutingContext
import me.snoty.node.NodeWithSettings

interface NodeRouteFactory {
	operator fun invoke(
		route: String,
		method: HttpMethod,
		verifyUser: Boolean = true,
		block: suspend RoutingContext.(NodeWithSettings) -> Unit,
	)
}
