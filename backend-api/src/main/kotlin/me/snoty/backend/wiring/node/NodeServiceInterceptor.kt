package me.snoty.backend.wiring.node

import me.snoty.backend.error.ServiceResult
import me.snoty.core.flow.Workflow
import me.snoty.core.node.NodeType
import me.snoty.core.user.UserId
import me.snoty.extension.hook.HookRegistry
import me.snoty.node.Node
import me.snoty.node.NodeCreatedHook
import me.snoty.node.NodeDeletedHook
import me.snoty.node.NodePosition
import me.snoty.node.NodeService
import me.snoty.node.NodeSettings
import me.snoty.node.NodeUpdatedHook
import me.snoty.node.NodeWithSettings
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single

@Single(binds = [NodeService::class, NodeServiceInternal::class])
class NodeServiceInterceptor(
	@Named("adapter") private val delegate: NodeServiceInternal,
	private val hookRegistry: HookRegistry,
) : NodeServiceInternal by delegate {
	override suspend fun <S : NodeSettings> create(
		userId: UserId,
		flow: Workflow,
		type: NodeType,
		name: String,
		position: NodePosition,
		settings: S,
	) =
		delegate.create(userId, flow, type, name, position, settings).also {
			hookRegistry.executeHooks(NodeCreatedHook::class, it)
		}

	override suspend fun patch(node: Node, patchRequest: NodePatch): ServiceResult =
		delegate.patch(node, patchRequest).also {
			if (it !is NodeServiceResults.NodeUpdated) return@also

			hookRegistry.executeHooks(NodeUpdatedHook::class, it.node)
		}

	override suspend fun updateSettings(node: Node, settings: NodeSettings): ServiceResult =
		delegate.updateSettings(node, settings).also {
			if (it !is NodeServiceResults.NodeUpdated) return@also

			hookRegistry.executeHooks(NodeUpdatedHook::class, it.node)
		}

	override suspend fun delete(node: NodeWithSettings) =
		delegate.delete(node).also {
			if (it !is NodeServiceResults.NodeDeleted) return@also

			hookRegistry.executeHooks(NodeDeletedHook::class, node)
		}
}
