package me.snoty.node.notion

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.accept
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.header
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import me.snoty.node.notion.page.NotionPageCreateDTO
import me.snoty.node.notion.page.NotionPageCreateResponse
import me.snoty.node.notion.page.NotionPageUpdateDTO
import org.koin.core.annotation.Factory
import org.koin.core.annotation.InjectedParam

const val NOTION_BASE_URL = "https://api.notion.com/v1"

@Suppress("UnusedReceiverParameter") // namespacing - on purpose
val HttpHeaders.NotionVersion
	get() = "Notion-Version"

interface NotionAPI {
	suspend fun createPage(pageCreateDTO: NotionPageCreateDTO): NotionPageCreateResponse
	suspend fun updatePage(id: String, pageUpdateDTO: NotionPageUpdateDTO): HttpResponse
	suspend fun deletePage(id: String): HttpResponse
}

@Factory
class NotionAPIFactory(private val client: HttpClient) {
	operator fun invoke(token: String): NotionAPI = NotionAPIImpl(client, token)
}

class NotionAPIImpl(
	private val client: HttpClient,
	@InjectedParam private val token: String,
) : NotionAPI {
	override suspend fun createPage(pageCreateDTO: NotionPageCreateDTO): NotionPageCreateResponse =
		client.post("$NOTION_BASE_URL/pages") {
			bearerAuth(token)
			header(HttpHeaders.NotionVersion, "2022-06-28")
			contentType(ContentType.Application.Json)
			accept(ContentType.Application.Json)
			setBody(pageCreateDTO)
		}.body()

	override suspend fun updatePage(id: String, pageUpdateDTO: NotionPageUpdateDTO): HttpResponse =
		client.patch("$NOTION_BASE_URL/pages/$id") {
			bearerAuth(token)
			header(HttpHeaders.NotionVersion, "2022-06-28")
			contentType(ContentType.Application.Json)
			accept(ContentType.Application.Json)
			setBody(pageUpdateDTO)
		}

	override suspend fun deletePage(id: String): HttpResponse =
		client.patch("$NOTION_BASE_URL/pages/$id") {
			bearerAuth(token)
			header(HttpHeaders.NotionVersion, "2022-06-28")
			contentType(ContentType.Application.Json)
			accept(ContentType.Application.Json)
			setBody("{\"archived\": true}")
		}
}
