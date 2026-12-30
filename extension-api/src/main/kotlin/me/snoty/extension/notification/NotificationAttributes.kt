@file:Suppress("FunctionName") // uppercase function names should convey the constructor-like function

package me.snoty.extension.notification

import kotlinx.serialization.Serializable
import me.snoty.core.flow.FlowId
import me.snoty.core.node.NodeId
import me.snoty.extension.observability.FLOW_ID
import me.snoty.extension.observability.NODE_ID

typealias NotificationAttributes = Map<String, String>

@Serializable
enum class NotificationAttribute(val key: String) {
	TYPE("notificationType"),

	DEBUG_DETAILS_CONTENT("debugDetails.content"),

	/**
	 * E.g. json, xml
	 */
	DEBUG_DETAILS_LANGUAGE("debugDetails.language"),
}

fun NotificationAttributes(
	type: String,
	flowId: FlowId,
	nodeId: NodeId,
	vararg extra: Pair<String, String>,
) = NotificationAttributes(
	type,
	flowId,
	NODE_ID.key to nodeId.value,
	*extra,
)

fun NotificationAttributes(
	type: String,
	flowId: FlowId,
	vararg extra: Pair<String, String>,
): NotificationAttributes = NotificationAttributes(
	type,
	FLOW_ID.key to flowId.value,
	*extra,
)

fun NotificationAttributes(
	type: String,
	vararg extra: Pair<String, String>,
): NotificationAttributes = mapOf(
	NotificationAttribute.TYPE.key to type,
	*extra,
)

fun NotificationAttributes(
	vararg keys: Pair<NotificationAttribute, String?>,
): NotificationAttributes =
	keys
		.mapNotNull { [attribute, value] ->
			value?.let { attribute.key to it }
		}
		.toMap()
