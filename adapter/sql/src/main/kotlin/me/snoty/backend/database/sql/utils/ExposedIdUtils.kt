package me.snoty.backend.database.sql.utils

import me.snoty.core.flow.FlowId
import me.snoty.core.node.NodeId
import me.snoty.core.node.NodeType
import me.snoty.core.notification.NotificationId
import me.snoty.core.user.UserId
import me.snoty.utils.toUuid
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.ColumnType
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.TextColumnType
import org.jetbrains.exposed.v1.core.UuidColumnType

class UserIdColumnType : ColumnType<UserId>() {
	private val delegate = TextColumnType()

	override fun sqlType() = delegate.sqlType()

	override fun valueFromDB(value: Any): UserId =
		UserId(delegate.valueFromDB(value))

	override fun notNullValueToDB(value: UserId): Any =
		delegate.notNullValueToDB(value.value)
}

fun Table.userId(name: String): Column<UserId> =
	registerColumn(name, UserIdColumnType())

class NotificationIdColumnType : ColumnType<NotificationId>() {
	private val delegate = UuidColumnType()

	override fun sqlType() = delegate.sqlType()

	override fun valueFromDB(value: Any): NotificationId =
		NotificationId(delegate.valueFromDB(value).toString())

	override fun notNullValueToDB(value: NotificationId): Any =
		delegate.notNullValueToDB(value.value.toUuid())
}

fun Table.notificationId(name: String): Column<NotificationId> =
	registerColumn(name, NotificationIdColumnType())

class FlowIdColumnType : ColumnType<FlowId>() {
	private val delegate = UuidColumnType()

	override fun sqlType() = delegate.sqlType()

	override fun valueFromDB(value: Any): FlowId =
		FlowId(delegate.valueFromDB(value).toString())

	override fun notNullValueToDB(value: FlowId): Any =
		delegate.notNullValueToDB(value.value.toUuid())
}

fun Table.flowId(name: String): Column<FlowId> =
	registerColumn(name, FlowIdColumnType())

class NodeIdColumnType : ColumnType<NodeId>() {
	private val delegate = UuidColumnType()

	override fun sqlType() = delegate.sqlType()

	override fun valueFromDB(value: Any): NodeId =
		NodeId(delegate.valueFromDB(value).toString())

	override fun notNullValueToDB(value: NodeId): Any =
		delegate.notNullValueToDB(value.value.toUuid())
}

fun Table.nodeId(name: String): Column<NodeId> =
	registerColumn(name, NodeIdColumnType())

class NodeTypeColumnType : ColumnType<NodeType>() {
	private val delegate = TextColumnType()

	override fun sqlType() = delegate.sqlType()

	override fun valueFromDB(value: Any): NodeType =
		NodeType(delegate.valueFromDB(value))

	override fun notNullValueToDB(value: NodeType): Any =
		delegate.notNullValueToDB(value.value)
}

fun Table.nodeType(name: String): Column<NodeType> =
	registerColumn(name, NodeTypeColumnType())
