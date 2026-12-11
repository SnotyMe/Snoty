package me.snoty.backend.errors

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import kotlinx.serialization.Serializable

@Serializable
open class ServiceResult(
	val httpCode: Int,
	val message: String,
	val details: String? = null,
) {
	constructor(
		httpCode: HttpStatusCode,
		message: String,
		details: String? = null,
	) : this(
		httpCode = httpCode.value,
		message = message,
		details = details,
	)
}

suspend fun ApplicationCall.respondServiceResult(result: ServiceResult) {
	respond(HttpStatusCode.fromValue(result.httpCode), result)
}
