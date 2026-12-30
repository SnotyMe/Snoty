package me.snoty.node.todoist

import io.ktor.http.HttpMethod
import io.ktor.http.URLBuilder
import io.ktor.server.response.respondRedirect
import io.ktor.server.response.respondText
import kotlinx.coroutines.flow.toList
import kotlinx.serialization.Serializable
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.NodeOutput
import me.snoty.extension.data.get
import me.snoty.extension.error.BadRequestException
import me.snoty.extension.schema.FieldCensored
import me.snoty.extension.state.DiffResult
import me.snoty.node.Icon
import me.snoty.node.NodeHandleContext
import me.snoty.node.NodeHandler
import me.snoty.node.NodeSettings
import me.snoty.node.NodeWithSettings
import me.snoty.node.RegisterNode
import me.snoty.node.logger
import me.snoty.node.metadata.NodeStereotype
import me.snoty.node.persistence.NodePersistenceFactory
import me.snoty.node.persistence.invoke
import me.snoty.node.routing.NodeHandlerRouteFactory
import me.snoty.node.todoist.oauth.TodoistOAuth
import me.snoty.utils.http.respondStatus
import org.bson.Document
import org.koin.core.annotation.Single

@Serializable
data class TodoistSettings(
	@FieldCensored
	val token: String,
	val projectId: String?,
	val sectionId: String?,
) : NodeSettings

@RegisterNode(
	name = "todoist",
	displayName = "Todoist",
	icon = Icon(name = "logos-todoist-icon"),
	stereotype = NodeStereotype.END,
	settingsType = TodoistSettings::class,
	inputType = TodoistInput::class,
)
@Single
class TodoistNodeHandler(
	private val apiFactory: TodoistAPIFactory,
	persistenceFactory: NodePersistenceFactory,
	nodeHandlerRouteFactory: NodeHandlerRouteFactory,
	config: TodoistConfig,
	oauth: TodoistOAuth,
) : NodeHandler {
	@Serializable
	data class Task(val externalId: String, val todoistId: String)

	private val taskService = persistenceFactory<Task>("tasks")

	init {
		val authUrl = URLBuilder("https://todoist.com/oauth/authorize")
			.apply {
				parameters["client_id"] = config.clientId
				parameters["scope"] = "data:read_write"
			}
			.build()

		nodeHandlerRouteFactory("authorize", HttpMethod.Get, authenticated = false) {
			call.respondRedirect(authUrl)
		}
		nodeHandlerRouteFactory("callback", HttpMethod.Get, authenticated = false) {
			val code = call.parameters["code"]
				?: return@nodeHandlerRouteFactory call.respondStatus(BadRequestException("Missing code parameter"))

			val token = oauth.exchangeToken(code)
			call.respondText(token)
		}
	}

	context(ctx: NodeHandleContext)
	override suspend fun process(node: NodeWithSettings, input: NodeInput): NodeOutput {
		val settings = node.settings as TodoistSettings
		val api = apiFactory(settings.token)

		val tasks = taskService.getEntities(node).toList()
		input.forEach {
			val data = it.get<TodoistInput>()
			val diff = it.get<Document>()["diff"] as? DiffResult
				?: error("No diff included in the input for ${data.id} - did you forget to add a DiffInjector node?")

			suspend fun create() {
				api.createTask(
					data.toTaskCreateDTO(
						projectId = settings.projectId,
						sectionId = settings.sectionId,
					),
				)
					.also { response ->
						taskService.persistEntity(
							node = node,
							entityId = data.id,
							entity = Task(externalId = data.id, todoistId = response.id),
						)
					}
				logger.info("Created task: {}", data.content)
			}

			when (diff) {
				is DiffResult.Created -> create()

				is DiffResult.Updated -> {
					tasks.getTodoistId(data.id)
						?.let { taskId ->
							api.updateTask(taskId, data.toTaskUpdateDTO())
							logger.info("Updated task: {}", data.content)
						}
						?: create()
				}

				is DiffResult.Deleted -> {
					val taskId = tasks.getTodoistId(data.id)
						?: run {
							logger.error("Task {} for entity {} not found", data.content, data.id)
							return@forEach
						}
					api.closeTask(taskId)
					taskService.deleteEntity(node, data.id)
					logger.info("Closed task: {}", data.content)
				}

				is DiffResult.Unchanged -> {}
			}
		}

		return emptyList()
	}

	private fun List<Task>.getTodoistId(externalId: String) =
		firstOrNull { it.externalId == externalId }?.todoistId
}
