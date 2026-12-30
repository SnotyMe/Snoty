package me.snoty.backend.notification

import me.snoty.backend.database.sql.flowTransaction
import me.snoty.backend.database.sql.suspendTransaction
import me.snoty.core.notification.NotificationId
import me.snoty.extension.notification.AdminNotification
import me.snoty.extension.notification.NotificationAttributes
import org.jetbrains.exposed.v1.core.Count
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.literal
import org.jetbrains.exposed.v1.core.plus
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import org.jetbrains.exposed.v1.jdbc.upsertReturning
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single
import kotlin.time.Clock

@Single
@Named("adapter")
class SqlAdminNotificationService(
	private val db: Database,
	private val table: AdminNotificationTable,
) : AdminNotificationServiceInternal {
	override suspend fun send(
		matchAttributes: NotificationAttributes,
		title: String,
		description: String?,
		extraAttributes: NotificationAttributes,
	): AdminNotification = db.suspendTransaction {
		table.upsertReturning(
			// conflict target: only the attributes identify a Notification, the extras may differ every time
			table.attributes,
			table.open,
			onUpdate = {
				it[table.count] = table.count + 1
				it[table.lastSeenAt] = Clock.System.now()

				it[table.title] = title
				it[table.description] = description
				it[table.extraAttributes] = extraAttributes
			},
		) {
			it[table.open] = true

			it[table.title] = title
			it[table.description] = description
			it[table.attributes] = matchAttributes.toSortedMap()
			it[table.extraAttributes] = extraAttributes
		}.first().toAdminNotification(table)
	}

	override suspend fun resolve(matchAttributes: NotificationAttributes) =
		resolveImpl { table.attributes eq matchAttributes.toSortedMap() }

	override suspend fun resolve(id: NotificationId) =
		resolveImpl { table.id eq id }

	private suspend fun resolveImpl(matcher: () -> Op<Boolean>): Unit = db.suspendTransaction {
		table.update(where = {
			(table.open eq true) and matcher()
		}) {
			it[table.open] = null // null, not false, to allow multiple resolved notifications (null != null)
			it[table.resolvedAt] = Clock.System.now()
		}
	}

	override fun findAll() = db.flowTransaction {
		table.selectAll()
			.orderBy(table.lastSeenAt, SortOrder.DESC)
			.map { it.toAdminNotification(table) }
	}

	override suspend fun countUnresolved(): Long = db.suspendTransaction {
		val count = Count(literal("*"))
		table.select(count)
			.where { table.open eq true }
			.first()[count]
	}

	override suspend fun delete(id: NotificationId): Boolean = db.suspendTransaction {
		table.deleteWhere { table.id eq id } > 0
	}
}
