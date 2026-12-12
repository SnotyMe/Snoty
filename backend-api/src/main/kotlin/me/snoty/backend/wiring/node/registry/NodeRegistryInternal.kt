package me.snoty.backend.wiring.node.registry

import me.snoty.core.node.NodeType
import me.snoty.node.NodeHandler
import me.snoty.node.metadata.NodeMetadata
import me.snoty.node.metadata.NodeStereotype
import me.snoty.node.registry.NodeRegistry
import kotlin.reflect.KClass

interface NodeRegistryInternal : NodeRegistry {
	fun lookupHandler(nodeType: NodeType): NodeHandler?

	/**
	 * Highly specific function that returns all types for nodes of a given stereotype.
	 * This is useful for building a database query for all start nodes, for example.
	 */
	fun lookupTypesByStereotype(stereotype: NodeStereotype): List<NodeType>

	fun registerHandler(metadata: NodeMetadata, handler: NodeHandler)

	fun getHandlers(): Map<NodeType, NodeHandler>
	fun getMetadata(): Map<NodeType, NodeMetadata>

	override fun getMetadataOrNull(type: NodeType): NodeMetadata? = getMetadata()[type]

	override fun getMetadataOrNull(nodeHandlerClass: KClass<out NodeHandler>): NodeMetadata? =
		getHandlers().entries.find { it.value::class == nodeHandlerClass }?.key
			?.let(::getMetadata)
}
