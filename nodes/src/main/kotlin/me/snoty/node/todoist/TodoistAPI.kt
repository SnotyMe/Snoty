package me.snoty.node.todoist

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import me.snoty.backend.utils.http.permittedStatusCodes
import me.snoty.node.todoist.model.TodoistTaskCreateDTO
import me.snoty.node.todoist.model.TodoistTaskCreateResponse
import me.snoty.node.todoist.model.TodoistTaskUpdateDTO
import org.koin.core.annotation.Factory
import org.koin.core.annotation.InjectedParam

interface TodoistAPI {
	suspend fun createTask(taskCreateDTO: TodoistTaskCreateDTO): TodoistTaskCreateResponse
	suspend fun updateTask(id: String, taskUpdateDTO: TodoistTaskUpdateDTO): HttpResponse
	suspend fun closeTask(id: String): HttpResponse
}

private const val TODOIST_BASE_URL = "https://api.todoist.com/rest/v2"

@Factory
class TodoistAPIFactory(private val client: HttpClient) {
	operator fun invoke(token: String): TodoistAPI = TodoistAPIImpl(client, token)
}

class TodoistAPIImpl(private val client: HttpClient, @InjectedParam private val token: String) : TodoistAPI {
	override suspend fun createTask(taskCreateDTO: TodoistTaskCreateDTO): TodoistTaskCreateResponse =
		client.post("$TODOIST_BASE_URL/tasks") {
			header("Authorization", "Bearer $token")
			contentType(ContentType.Application.Json)
			accept(ContentType.Application.Json)
			setBody(taskCreateDTO)
		}.body()

	override suspend fun updateTask(id: String, taskUpdateDTO: TodoistTaskUpdateDTO) =
		client.post("$TODOIST_BASE_URL/tasks/$id") {
			header("Authorization", "Bearer $token")
			contentType(ContentType.Application.Json)
			setBody(taskUpdateDTO)
		}

	override suspend fun closeTask(id: String) =
		client.post("$TODOIST_BASE_URL/tasks/$id/close") {
			header("Authorization", "Bearer $token")

			// 404 is allowed - user may have closed the task themselves
			permittedStatusCodes = listOf(HttpStatusCode.NotFound)
		}
}
