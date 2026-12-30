package me.snoty.backend.notification

import me.snoty.backend.database.sql.flowTransaction
import me.snoty.backend.database.sql.suspendTransaction
import me.snoty.backend.database.sql.utils.containsAll
import me.snoty.core.notification.NotificationId
import me.snoty.core.user.UserId
import me.snoty.extension.notification.NotificationAttributes
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.plus
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import org.jetbrains.exposed.v1.jdbc.upsertReturning
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single
import kotlin.time.Clock

@Single
@Named("adapter")
class SqlNotificationService(private val db: Database, private val table: NotificationTable) : NotificationService {
	override suspend fun send(
		userId: UserId,
		matchAttributes: NotificationAttributes,
		title: String,
		description: String?,
		extraAttributes: NotificationAttributes,
	) = db.suspendTransaction {
		table.upsertReturning(
			table.userId,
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
			it[table.userId] = userId
			it[table.open] = true

			it[table.title] = title
			it[table.description] = description
			it[table.attributes] = matchAttributes.toSortedMap()
			it[table.extraAttributes] = extraAttributes
		}.first().toNotification(table)
	}

	override suspend fun resolve(userId: UserId, matchAttributes: NotificationAttributes) =
		resolveImpl(userId) { table.attributes.containsAll(matchAttributes) }

	override suspend fun resolve(userId: UserId, id: NotificationId) =
		resolveImpl(userId) { table.id eq id }

	private suspend fun resolveImpl(userId: UserId, matcher: () -> Op<Boolean>): Unit = db.suspendTransaction {
		table.update(where = {
			(table.open eq true) and (table.userId eq userId) and matcher()
		}) {
			it[table.open] = null // null, not false, to allow multiple resolved notifications (null != null)
			it[table.resolvedAt] = Clock.System.now()
		}
	}

	override fun findByUser(userId: UserId) = db.flowTransaction {
		table.selectAll()
			.where { table.userId eq userId }
			.orderBy(table.lastSeenAt, SortOrder.DESC)
			.map {
				it.toNotification(table)
			}
	}

	override suspend fun unresolvedByUser(userId: UserId): Long = db.suspendTransaction {
		table.selectAll()
			.where { (table.userId eq userId) and (table.open eq true) }
			.count()
	}

	override suspend fun delete(userId: UserId, id: NotificationId) = db.suspendTransaction {
		table.deleteWhere { (table.userId eq userId) and (table.id eq id) } > 0
	}
}
