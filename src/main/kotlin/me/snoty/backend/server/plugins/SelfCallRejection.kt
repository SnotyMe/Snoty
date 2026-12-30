package me.snoty.backend.server.plugins

import io.ktor.http.HttpHeaders
import io.ktor.server.application.createApplicationPlugin
import io.ktor.server.application.hooks.CallSetup
import io.ktor.server.request.header
import me.snoty.backend.utils.http.XSnoty
import me.snoty.extension.error.ForbiddenException

val SelfCallRejectionPlugin = createApplicationPlugin(name = "SelfCallRejection") {
	on(CallSetup) { call ->
		call.request.header(HttpHeaders.XSnoty)
			?: return@on

		throw ForbiddenException("Calls from Snoty are not permitted")
	}
}
