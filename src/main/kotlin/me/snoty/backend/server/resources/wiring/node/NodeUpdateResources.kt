package me.snoty.backend.server.resources.wiring.node

import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import me.snoty.backend.utils.respondServiceResult
import me.snoty.backend.wiring.node.NodePatch
import me.snoty.backend.wiring.node.NodePosition
import me.snoty.backend.wiring.node.NodeService
import me.snoty.core.node.NodeProperties

@Serializable
data class NodePatchRequest(
	val name: String? = null,
	val position: NodePosition? = null,
	val properties: NodeProperties? = null,
	val settings: JsonElement? = null,
)

fun Route.nodeUpdate(nodeService: NodeService) {
	put("{id}") {
		val node = getPersonalNodeOrNull() ?: return@put

		val settingsJson = call.receive<JsonElement>()
		val settings = deserializeSettings(node.type, settingsJson) ?: return@put

		val result = nodeService.updateSettings(node, settings)

		call.respondServiceResult(result)
	}

	patch("{id}") {
		val node = getPersonalNodeOrNull() ?: return@patch
		val request: NodePatchRequest = call.receive()

		val settings = request.settings?.let { settingsJson ->
			deserializeSettings(node.type, settingsJson) ?: return@patch
		}

		val patch = NodePatch(
			name = request.name,
			position = request.position,
			properties = request.properties,
			settings = settings,
		)
		nodeService.patch(node, patch)

		call.respond(HttpStatusCode.NoContent)
	}
}
