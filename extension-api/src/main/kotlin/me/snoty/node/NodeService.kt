package me.snoty.node

import kotlinx.coroutines.flow.Flow
import me.snoty.core.node.NodeType
import me.snoty.core.user.UserId

interface NodeService {
	fun getByType(userId: UserId, type: NodeType): Flow<StandaloneNode>
}
