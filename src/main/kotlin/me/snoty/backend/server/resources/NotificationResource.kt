package me.snoty.backend.server.resources

import io.ktor.http.HttpStatusCode
import io.ktor.openapi.jsonSchema
import io.ktor.server.auth.authenticate
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.openapi.describe
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import me.snoty.backend.authentication.Role
import me.snoty.backend.notification.AdminNotificationServiceInternal
import me.snoty.backend.notification.NotificationService
import me.snoty.backend.server.routing.Resource
import me.snoty.backend.utils.getUser
import me.snoty.backend.utils.requireAnyRole
import me.snoty.core.notification.NotificationId
import me.snoty.extension.notification.AdminNotification
import me.snoty.extension.notification.Notification
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single
import org.koin.ktor.ext.get as getDependency

@Single
@Named("notification")
fun notificationResource() = Resource {
	authenticate("jwt-auth") {
		notificationRoute()
		adminNotificationsRoute()
	}
}

private fun Route.notificationRoute() = route("notification") {
	val notificationService: NotificationService = getDependency()

	get("list") {
		val user = call.getUser()

		call.respond(notificationService.findByUser(user.id))
	}.describe {
		responses {
			HttpStatusCode.OK {
				schema = jsonSchema<List<Notification>>()
			}
		}
	}

	get("count") {
		val user = call.getUser()

		call.respond(notificationService.unresolvedByUser(user.id))
	}

	put("{id}/resolve") {
		val user = call.getUser()
		val notificationId = call.parameters["id"]?.let(::NotificationId)
			?: return@put call.respond(HttpStatusCode.BadRequest, "Notification ID is required")

		notificationService.resolve(user.id, notificationId)

		call.respond(HttpStatusCode.NoContent)
	}

	delete("{id}") {
		val user = call.getUser()
		val notificationId = call.parameters["id"]?.let(::NotificationId)
			?: return@delete call.respond(HttpStatusCode.BadRequest, "Notification ID is required")

		val result = notificationService.delete(user.id, notificationId)

		if (result) {
			call.respond(HttpStatusCode.NoContent)
		} else {
			call.respond(HttpStatusCode.NotFound)
		}
	}
}.describe {
	tag("notification")
}

private fun Route.adminNotificationsRoute() = route("admin-notifications") {
	val adminNotificationService: AdminNotificationServiceInternal = getDependency()

	get("list") {
		call.requireAnyRole(Role.ADMIN)

		val notifications = adminNotificationService.findAll()
		call.respond(notifications)
	}.describe {
		responses {
			HttpStatusCode.OK {
				schema = jsonSchema<List<AdminNotification>>()
			}
		}
	}

	get("count") {
		call.requireAnyRole(Role.ADMIN)

		call.respond(adminNotificationService.countUnresolved())
	}

	put("{id}/resolve") {
		call.requireAnyRole(Role.ADMIN)

		val notificationId = call.parameters["id"]?.let(::NotificationId)
			?: return@put call.respond(HttpStatusCode.BadRequest, "Notification ID is required")

		adminNotificationService.resolve(notificationId)

		call.respond(HttpStatusCode.NoContent)
	}

	delete("{id}") {
		call.requireAnyRole(Role.ADMIN)

		val notificationId = call.parameters["id"]?.let(::NotificationId)
			?: return@delete call.respond(HttpStatusCode.BadRequest, "Notification ID is required")

		val result = adminNotificationService.delete(notificationId)

		if (result) {
			call.respond(HttpStatusCode.NoContent)
		} else {
			call.respond(HttpStatusCode.NotFound)
		}
	}
}.describe {
	tag("admin-notifications")
}
