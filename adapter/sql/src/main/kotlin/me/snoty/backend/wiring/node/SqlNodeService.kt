package me.snoty.backend.wiring.node

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.Json
import me.snoty.backend.database.sql.flowTransaction
import me.snoty.backend.database.sql.suspendTransaction
import me.snoty.backend.error.ServiceResult
import me.snoty.backend.utils.hackyEncodeToString
import me.snoty.core.flow.FlowId
import me.snoty.core.flow.Workflow
import me.snoty.core.node.NodeId
import me.snoty.core.node.NodeType
import me.snoty.core.user.UserId
import me.snoty.node.FlowNode
import me.snoty.node.Node
import me.snoty.node.NodePosition
import me.snoty.node.NodeSettings
import me.snoty.node.NodeWithSettings
import me.snoty.node.StandaloneNode
import me.snoty.node.registry.NodeRegistry
import me.snoty.node.toRelational
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.statements.UpdateStatement
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.insertReturning
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.update
import org.jetbrains.exposed.v1.jdbc.updateReturning
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single
import kotlin.time.Clock

@Single
@Named("adapter")
class SqlNodeService(
	private val db: Database,
	private val json: Json,
	private val nodeRegistry: NodeRegistry,
	private val nodeTable: NodeTable,
	private val nodeConnectionTable: NodeConnectionTable,
) : NodeServiceInternal {
	override suspend fun get(userId: UserId?, id: NodeId): StandaloneNode? = db.suspendTransaction {
		nodeTable.selectAll()
			.where { (if (userId != null) nodeTable.userId eq userId else Op.TRUE) and (nodeTable.id eq id) }
			.firstOrNull()
			?.toStandalone(nodeTable, json, nodeRegistry)
	}

	override fun getByFlow(flowId: FlowId): Flow<FlowNode> = db.flowTransaction {
		val nodes = nodeTable.selectAll()
			.where { nodeTable.flowId eq flowId }
			.map { it.toStandalone(nodeTable, json, nodeRegistry) }

		val connections = nodeConnectionTable.selectAll()
			.where { nodeConnectionTable.from inList nodes.map { it.id } }
			.map { it[nodeConnectionTable.from].value to it[nodeConnectionTable.to].value }
			.groupBy({ it.first }, { it.second })

		nodes.map { node ->
			node.toRelational(
				next = connections[node.id],
			)
		}
	}

	override fun getByType(userId: UserId, type: NodeType): Flow<StandaloneNode> = db.flowTransaction {
		nodeTable.selectAll()
			.where { nodeTable.userId eq userId and (nodeTable.type eq type) }
			.map { it.toStandalone(nodeTable, json, nodeRegistry) }
	}

	override suspend fun <S : NodeSettings> create(
		userId: UserId,
		flow: Workflow,
		type: NodeType,
		name: String,
		position: NodePosition,
		settings: S,
	): StandaloneNode = db.suspendTransaction {
		nodeTable.insertReturning(nodeTable.columns) {
			it[nodeTable.flowId] = flow.id
			it[nodeTable.userId] = userId
			it[nodeTable.type] = type
			it[nodeTable.name] = name
			it[nodeTable.positionX] = position.x
			it[nodeTable.positionY] = position.y
			it[nodeTable.width] = position.width
			it[nodeTable.height] = position.height
			it[nodeTable.settings] = json.hackyEncodeToString(settings)
		}.first().toStandalone(nodeTable, json, nodeRegistry)
	}

	override suspend fun connect(from: Node, to: Node): ServiceResult = db.suspendTransaction {
		val insertCount = nodeConnectionTable.insert {
			it[nodeConnectionTable.from] = from.id
			it[nodeConnectionTable.to] = to.id
		}.insertedCount

		nodeTable.update({ nodeTable.id eq from.id }) {
			it[nodeTable.modifiedAt] = Clock.System.now()
		}

		when (insertCount) {
			0 -> NodeServiceResults.NodeNotFoundError(from.id)
			else -> NodeServiceResults.NodeConnected(from, to)
		}
	}

	override suspend fun disconnect(from: Node, to: Node): ServiceResult = db.suspendTransaction {
		val deleteCount = nodeConnectionTable.deleteWhere {
			(nodeConnectionTable.from eq from.id) and (nodeConnectionTable.to eq to.id)
		}

		nodeTable.update({ nodeTable.id eq from.id }) {
			it[nodeTable.modifiedAt] = Clock.System.now()
		}

		when (deleteCount) {
			0 -> NodeServiceResults.NodeNotFoundError(from.id)
			else -> NodeServiceResults.NodeDisconnected(from, to)
		}
	}

	override suspend fun patch(node: Node, patchRequest: NodePatch) = updateNode(node) {
		patchRequest.name?.let { name ->
			it[nodeTable.name] = name
		}

		patchRequest.position?.let { position ->
			it[nodeTable.positionX] = position.x
			it[nodeTable.positionY] = position.y
			it[nodeTable.width] = position.width
			it[nodeTable.height] = position.height
		}

		patchRequest.properties?.let { properties ->
			it[nodeTable.properties] = properties
		}

		patchRequest.settings?.let { settings ->
			it[nodeTable.settings] = json.hackyEncodeToString(settings)
		}
	}

	override suspend fun updateSettings(node: Node, settings: NodeSettings) = updateNode(node) {
		it[nodeTable.settings] = json.hackyEncodeToString(settings)
	}

	private suspend fun updateNode(node: Node, update: NodeTable.(UpdateStatement) -> Unit): ServiceResult = db.suspendTransaction {
		val result = nodeTable.updateReturning(where = { nodeTable.id eq node.id }) {
			update(it)
			it[nodeTable.modifiedAt] = Clock.System.now()
		}

		return@suspendTransaction when (val changedNode = result.singleOrNull()) {
			null -> NodeServiceResults.NodeNotFoundError(node.id)
			else -> NodeServiceResults.NodeUpdated(changedNode.toStandalone(nodeTable, json, nodeRegistry))
		}
	}

	override suspend fun delete(node: NodeWithSettings): ServiceResult = db.suspendTransaction {
		when (nodeTable.deleteWhere { nodeTable.id eq node.id }) {
			0 -> NodeServiceResults.NodeNotFoundError(node.id)
			else -> NodeServiceResults.NodeDeleted(node)
		}
	}
}
