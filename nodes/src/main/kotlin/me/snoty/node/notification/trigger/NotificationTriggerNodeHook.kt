package me.snoty.node.notification.trigger

import kotlinx.coroutines.flow.filter
import me.snoty.backend.notifications.Notification
import me.snoty.backend.notifications.NotificationSentHook
import me.snoty.backend.observability.FLOW_ID
import me.snoty.backend.scheduling.NodeScheduler
import me.snoty.backend.utils.bson.encode
import me.snoty.backend.wiring.data.IntermediateDataMapperRegistry
import me.snoty.backend.wiring.node.NodeService
import me.snoty.backend.wiring.node.registry.NodeRegistry
import org.bson.codecs.configuration.CodecRegistry
import org.koin.core.annotation.Single
import org.slf4j.event.Level

@Single
class NotificationTriggerNodeHook(
	private val nodeScheduler: NodeScheduler,
	private val intermediateDataMapperRegistry: IntermediateDataMapperRegistry,
	private val codecRegistry: CodecRegistry,
	private val nodeService: NodeService,
	private val nodeRegistry: NodeRegistry,
) : NotificationSentHook {
	override suspend fun invoke(data: Notification) {
		val notification = data.toDto()
		val inputDocument = codecRegistry.encode(notification)
		val mapper = intermediateDataMapperRegistry.getFirstCompatibleMapper(inputDocument::class)
		val input = listOf(mapper.serialize(inputDocument))

		val nodeMetadata = nodeRegistry.getMetadata(NotificationTriggerNodeHandler::class)

		val notificationFlowId = data.attributes[FLOW_ID.key]
		val nodes = nodeService.getByType(data.userId, nodeMetadata.type)
			.filter {
				// prevent recursion
				if (it.flowId.value == notificationFlowId) return@filter false

				val settings = it.settings as NotificationTriggerNodeSettings
				if (!settings.global && it.flowId.value != notificationFlowId) return@filter false

				if (settings.onlyNew) return@filter data.count == 1

				true
			}

		nodes.collect {
			nodeScheduler.trigger(it, Level.INFO, input)
		}
	}
}
