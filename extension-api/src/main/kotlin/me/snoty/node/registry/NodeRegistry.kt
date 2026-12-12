package me.snoty.node.registry

import me.snoty.core.node.NodeType
import me.snoty.node.NodeHandler
import me.snoty.node.metadata.NodeMetadata
import kotlin.reflect.KClass

interface NodeRegistry {
	fun getMetadataOrNull(type: NodeType): NodeMetadata?
	fun getMetadata(nodeType: NodeType): NodeMetadata =
		getMetadataOrNull(nodeType) ?: throw IllegalArgumentException("No metadata found for $nodeType")

	fun getMetadataOrNull(nodeHandlerClass: KClass<out NodeHandler>): NodeMetadata?
	fun getMetadata(nodeHandlerClass: KClass<out NodeHandler>): NodeMetadata =
		getMetadataOrNull(nodeHandlerClass) ?: throw IllegalArgumentException("No metadata found for $nodeHandlerClass")
}
