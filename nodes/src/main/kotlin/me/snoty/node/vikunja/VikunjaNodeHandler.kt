package me.snoty.node.vikunja

import io.vikunja.client.models.VikunjaTask
import kotlinx.coroutines.flow.toList
import kotlinx.serialization.Serializable
import me.snoty.extension.credential.CredentialRef
import me.snoty.extension.credential.resolve
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.NodeOutput
import me.snoty.extension.data.get
import me.snoty.extension.data.iterableStructOutput
import me.snoty.extension.error.fail
import me.snoty.extension.schema.FieldDefaultValue
import me.snoty.extension.schema.FieldHidden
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
import me.snoty.node.vikunja.model.VikunjaFormat
import me.snoty.node.vikunja.model.VikunjaTaskInput
import me.snoty.node.vikunja.model.VikunjaTaskOutput
import me.snoty.node.vikunja.model.toOutput
import org.bson.Document
import org.koin.core.annotation.Single

@Serializable
data class VikunjaSettings(
	val credentials: CredentialRef<VikunjaCredential>? = null,

	@FieldDefaultValue("MARKDOWN")
	@FieldHidden
	val format: VikunjaFormat = VikunjaFormat.MARKDOWN,
) : NodeSettings

@RegisterNode(
	name = "vikunja",
	displayName = "Vikunja",
	icon = Icon(name = "selfhst-vikunja"),
	stereotype = NodeStereotype.END,
	settingsType = VikunjaSettings::class,
	inputType = VikunjaTaskInput::class,
	outputType = VikunjaTaskOutput::class,
)
@Single
class VikunjaNodeHandler(
	private val apiFactory: VikunjaAPIFactory,
	persistenceFactory: NodePersistenceFactory,
) : NodeHandler {
	@Serializable
	data class Task(val externalId: String, val vikunjaId: Long)

	private val taskService = persistenceFactory<Task>("tasks")

	context(ctx: NodeHandleContext)
	override suspend fun process(node: NodeWithSettings, input: NodeInput): NodeOutput {
		val settings = node.settings as VikunjaSettings
		val credential = settings.credentials.resolve()
		val api = apiFactory(settings, credential)

		val tasks = taskService.getEntities(node).toList()
		val updatedTasks = input.mapNotNull {
			val data = it.get<VikunjaTaskInput>()
			val diff = it.get<Document>()["diff"] as? DiffResult

			suspend fun create(): VikunjaTask {
				val task = api.createTask(data)
					.also { response ->
						taskService.persistEntity(
							node = node,
							entityId = data.id,
							entity = Task(externalId = data.id, vikunjaId = response.id ?: fail("Vikunja Response for ${data.id} has no ID")),
						)
					}
				logger.info("Created task: {}", data.title)
				return task
			}

			when (diff) {
				null, is DiffResult.Created -> create()

				is DiffResult.Updated ->
					tasks.getVikunjaId(data.id)
						?.let { taskId ->
							val updated = api.updateTask(taskId, data)
							logger.info("Updated task: {}", data.title)
							updated
						}
						?: create()

				is DiffResult.Deleted -> {
					val taskId = tasks.getVikunjaId(data.id)
						?: run {
							logger.error("Task {} for entity {} not found", data.title, data.id)
							return@mapNotNull null
						}
					api.closeTask(taskId)
					taskService.deleteEntity(node, data.id)
					logger.info("Closed task: {}", data.title)
					null
				}

				is DiffResult.Unchanged -> null
			}
		}.map(VikunjaTask::toOutput)

		return iterableStructOutput(updatedTasks)
	}

	private fun List<Task>.getVikunjaId(externalId: String) =
		firstOrNull { it.externalId == externalId }?.vikunjaId
}
