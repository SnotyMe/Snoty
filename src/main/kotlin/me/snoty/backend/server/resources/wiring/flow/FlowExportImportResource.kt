package me.snoty.backend.server.resources.wiring.flow

import io.ktor.http.ContentDisposition
import io.ktor.http.HttpHeaders
import io.ktor.server.request.receive
import io.ktor.server.request.receiveNullable
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import kotlinx.serialization.Serializable
import me.snoty.backend.utils.getUser
import me.snoty.backend.wiring.flow.ImportFlow
import me.snoty.backend.wiring.flow.export.FlowExportService
import me.snoty.backend.wiring.flow.import.FlowImportService
import me.snoty.core.flow.FlowId
import org.koin.ktor.ext.get

@Serializable
private data class ExportOptions(
	val withSensitiveData: Boolean = false,
)

@Serializable
data class FlowImportResponse(val id: FlowId)

fun Route.flowExportImportResource() {
	val exportService: FlowExportService = get()
	val importService: FlowImportService = get()

	route("{id}") {
		get("export") {
			val flow = getPersonalFlowOrNull() ?: return@get

			val exported = exportService.export(flow)

			call.response.header(
				HttpHeaders.ContentDisposition,
				ContentDisposition.Attachment.withParameter(ContentDisposition.Parameters.FileName, "${flow.name}.json")
					.toString(),
			)
			call.respond(exported)
		}

		post("export") {
			val options: ExportOptions? = call.receiveNullable()
			val flow = getPersonalFlowOrNull() ?: return@post

			val censor = options?.withSensitiveData?.let { !it } ?: true
			val exported = exportService.export(flow, censor = censor)

			call.respond(exported)
		}
	}

	post("import") {
		val user = call.getUser()

		val imported: ImportFlow = call.receive()
		val createdId = importService.import(user.id, imported)
		val response = FlowImportResponse(createdId)

		call.respond(response)
	}
}
