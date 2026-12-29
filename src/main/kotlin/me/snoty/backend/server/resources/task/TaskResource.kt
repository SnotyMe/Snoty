package me.snoty.backend.server.resources.task

import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.routing.openapi.*
import kotlinx.serialization.Serializable
import me.snoty.backend.authentication.Role
import me.snoty.backend.server.routing.Resource
import me.snoty.backend.task.AdminTask
import me.snoty.backend.task.AdminTaskManager
import me.snoty.backend.utils.getUserRoles
import me.snoty.backend.utils.requireAnyRole
import me.snoty.extension.error.BadRequestException
import me.snoty.extension.scheduling.JobSchedule
import me.snoty.utils.http.respondStatus
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single

@Serializable
data class AdminTaskDto(val name: String, val displayName: String, val schedule: JobSchedule)

fun AdminTask.toDto() = AdminTaskDto(name, displayName, schedule)

@Single
@Named("task")
fun taskResources(taskManager: AdminTaskManager) = Resource {

	authenticate("jwt-auth") {
		route("/admin/tasks") {
			get("list") {
				val roles = call.getUserRoles()

				val filteredTasks = taskManager.getAllTasks().filter {
					roles.contains(Role.ADMIN) || roles.contains(Role(it.name))
				}.map(AdminTask::toDto)

				call.respond(filteredTasks)
			}

			post("trigger") {
				val action = call.queryParameters["action"] ?: return@post call.respondStatus(BadRequestException("Action is missing"))
				call.requireAnyRole(Role.ADMIN, Role(action))

				taskManager.execute(action)

				call.respond(HttpStatusCode.OK)
			}
		}.describe {
			tag("admin-tasks")
		}
	}
}
