@file:Suppress("detekt:Filename")

package me.snoty.backend.server.resources.wiring.node

import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.RoutingContext
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.serializerOrNull
import me.snoty.backend.server.plugins.void
import me.snoty.backend.utils.getUser
import me.snoty.backend.utils.http.invalidNodeId
import me.snoty.backend.utils.http.nodeNotFound
import me.snoty.backend.wiring.node.NodeServiceInternal
import me.snoty.core.node.NodeId
import me.snoty.core.node.NodeType
import me.snoty.node.NodeSettings
import me.snoty.node.StandaloneNode
import me.snoty.node.metadata.NodeMetadata
import me.snoty.node.registry.NodeRegistry
import org.koin.ktor.ext.get

suspend fun RoutingContext.getPersonalNodeOrNull(): StandaloneNode? {
	val nodeService: NodeServiceInternal = call.get()

	val user = call.getUser()
	val id = call.parameters["id"]?.let(::NodeId)
		?: return void { call.invalidNodeId() }

	return nodeService.get(user.id, id) ?: void { call.nodeNotFound(id) }
}

@OptIn(InternalSerializationApi::class)
suspend fun RoutingContext.deserializeSettings(nodeType: NodeType, settingsJson: JsonElement): NodeSettings? {
	val nodeRegistry: NodeRegistry = call.get()
	val metadata = nodeRegistry.getMetadata(nodeType)

	val serializer = metadata.settingsClass.serializerOrNull()
		?: return void { noSerializerFound(metadata) }

	val json: Json = call.get()
	return json.decodeFromJsonElement(serializer, settingsJson)
}

suspend fun RoutingContext.noSerializerFound(metadata: NodeMetadata) = call.respond(
	HttpStatusCode.BadRequest,
	"No serializer found for ${metadata.settingsClass}",
)
