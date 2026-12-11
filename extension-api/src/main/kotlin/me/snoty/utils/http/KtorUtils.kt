package me.snoty.utils.http

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import me.snoty.extension.error.HttpStatusException

suspend fun <E : HttpStatusException> ApplicationCall.respondStatus(status: E) {
	respond(status.code, status as HttpStatusException)
}

/**
 * Mirrored from io/ktor/client/plugins/HttpRedirect.kt
 */
fun HttpStatusCode.isRedirect(): Boolean = when (value) {
	HttpStatusCode.MovedPermanently.value,
	HttpStatusCode.Found.value,
	HttpStatusCode.TemporaryRedirect.value,
	HttpStatusCode.PermanentRedirect.value,
	HttpStatusCode.SeeOther.value -> true

	else -> false
}
