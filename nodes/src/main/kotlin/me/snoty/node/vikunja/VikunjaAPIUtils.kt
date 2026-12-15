package me.snoty.node.vikunja

import io.ktor.client.plugins.api.*
import io.ktor.client.request.*
import io.ktor.content.*
import io.ktor.http.*

val JsonPatchContentType = createClientPlugin("JsonPatchContentType") {
	on(Send) { request ->
		val body = request.body
		if (request.method == HttpMethod.Patch && body is TextContent) {
			request.setBody(TextContent(body.text, ContentType(ContentType.Application.TYPE, "json-patch+json")))
		}
		proceed(request)
	}
}
