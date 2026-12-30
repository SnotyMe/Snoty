@file:UsesBackendApi

package me.snoty.node.vikunja

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.statement.HttpResponse
import io.ktor.serialization.kotlinx.json.json
import io.vikunja.client.apis.LabelsApi
import io.vikunja.client.apis.TasksApi
import io.vikunja.client.infrastructure.ApiClient
import io.vikunja.client.models.VikunjaJsonPatchOp
import io.vikunja.client.models.VikunjaLabel
import io.vikunja.client.models.VikunjaLabelTaskBulk
import io.vikunja.client.models.VikunjaTask
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.modules.serializersModuleOf
import me.snoty.backend.UsesBackendApi
import me.snoty.backend.utils.http.NodeHttpClientConfigurer
import me.snoty.backend.utils.serialization.UriSerializer
import me.snoty.node.vikunja.model.VikunjaLabelInput
import me.snoty.node.vikunja.model.VikunjaTaskInput
import me.snoty.node.vikunja.model.toVikunjaTask
import me.snoty.node.vikunja.model.toVikunjaTaskReadOneBody
import org.koin.core.annotation.Factory
import org.koin.core.annotation.InjectedParam
import java.net.URI

interface VikunjaAPI {
	suspend fun createTask(task: VikunjaTaskInput): VikunjaTask
	suspend fun updateTask(id: Long, task: VikunjaTaskInput): VikunjaTask
	suspend fun closeTask(id: Long): HttpResponse
}

@Factory
class VikunjaAPIFactory(
	private val client: HttpClient,
	private val nodeHttpClientConfigurer: NodeHttpClientConfigurer,
) {
	operator fun invoke(settings: VikunjaSettings, credential: VikunjaCredential): VikunjaAPI =
		VikunjaAPIImpl(
			client = client,
			nodeHttpClientConfigurer = nodeHttpClientConfigurer,
			settings = settings,
			credential = credential,
		)
}

class VikunjaAPIImpl(
	private val client: HttpClient,
	private val nodeHttpClientConfigurer: NodeHttpClientConfigurer,
	@InjectedParam private val settings: VikunjaSettings,
	@InjectedParam private val credential: VikunjaCredential,
) : VikunjaAPI {
	private fun <T : ApiClient> api(function: (String, HttpClientEngine, (HttpClientConfig<*>) -> Unit) -> T) =
		function("${credential.normalizedBaseUrl}/api/v2", client.engine) {
			nodeHttpClientConfigurer.configure(it)

			it.installOrReplace(ContentNegotiation) {
				json(
					Json {
						serializersModule = serializersModuleOf(URI::class, UriSerializer)
					},
				)
			}
			it.install(JsonPatchContentType)
		}.apply {
			setBearerToken(credential.apiToken)
		}

	private val taskApi = api(::TasksApi)
	private val labelApi = api(::LabelsApi)

	override suspend fun createTask(task: VikunjaTaskInput): VikunjaTask {
		val created = taskApi.tasksCreate(
			project = task.projectId,
			format = settings.format.apiValue,
			vikunjaTask = task.toVikunjaTask(),
		).body()

		val labels = replaceLabels(created, task.labels)

		return created.copy(labels = labels)
	}

	override suspend fun updateTask(id: Long, task: VikunjaTaskInput): VikunjaTask {
		val updated = taskApi.tasksUpdate(
			id,
			format = settings.format.apiValue,
			vikunjaTaskReadOneBody = task.toVikunjaTaskReadOneBody(),
		).body()

		val labels = replaceLabels(updated, task.labels)

		return updated.copy(labels = labels)
	}

	override suspend fun closeTask(id: Long): HttpResponse =
		taskApi.patchTasksRead(
			id,
			listOf(
				VikunjaJsonPatchOp(
					op = VikunjaJsonPatchOp.Op.replace,
					path = "/${VikunjaTask::done.name}",
					value = JsonPrimitive(true),
				),
			),
		).response

	private suspend fun replaceLabels(task: VikunjaTask, labels: List<VikunjaLabelInput>): List<VikunjaLabel> {
		labelApi.taskLabelsBulkReplace(
			task.id!!,
			VikunjaLabelTaskBulk(
				labels = labels.map { VikunjaLabel(id = it.id) },
			),
		)

		return labelApi.taskLabelsList(task = task.id)
			.body()
			.items
			?.map {
				VikunjaLabel(
					id = it.id,
					title = it.title,
					description = it.description,
					hexColor = it.hexColor,
				)
			}
			?: emptyList()
	}
}
