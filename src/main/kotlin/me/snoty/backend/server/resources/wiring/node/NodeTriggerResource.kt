package me.snoty.backend.server.resources.wiring.node

import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.Contextual
import kotlinx.serialization.Serializable
import me.snoty.backend.data.impl.BsonIntermediateDataMapper
import me.snoty.extension.scheduling.NodeScheduler
import org.bson.Document
import org.slf4j.event.Level

fun Route.nodeTrigger(nodeScheduler: NodeScheduler, bsonIntermediateDataMapper: BsonIntermediateDataMapper) {
    @Serializable
    data class NodeTriggerRequest(val logLevel: Level, val input: List<@Contextual Document>)

    post("{id}/trigger") {
        val node = getPersonalNodeOrNull() ?: return@post

        val triggerRequest = call.receive<NodeTriggerRequest>()
        val input = triggerRequest.input.map(bsonIntermediateDataMapper::serialize)

        val result = nodeScheduler.trigger(node, logLevel = triggerRequest.logLevel, input = input)
            ?: return@post call.respond(HttpStatusCode.Accepted)

        call.respond(HttpStatusCode.Accepted, result)
    }
}
