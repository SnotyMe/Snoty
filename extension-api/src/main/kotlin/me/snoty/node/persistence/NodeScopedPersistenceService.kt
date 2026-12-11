package me.snoty.node.persistence

import me.snoty.node.Node

interface NodeScopedPersistenceService {
	suspend fun delete(node: Node)
}
