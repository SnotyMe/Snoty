package me.snoty.node.notification.trigger

import kotlinx.coroutines.flow.filter
import me.snoty.extension.data.IntermediateDataMapperRegistry
import me.snoty.extension.notification.Notification
import me.snoty.extension.notification.NotificationSentHook
import me.snoty.extension.observability.FLOW_ID
import me.snoty.extension.scheduling.NodeScheduler
import me.snoty.node.NodeService
import me.snoty.node.registry.NodeRegistry
import me.snoty.utils.bson.encode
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
