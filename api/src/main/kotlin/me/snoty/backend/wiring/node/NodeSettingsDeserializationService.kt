package me.snoty.backend.wiring.node

import io.github.oshai.kotlinlogging.KotlinLogging
import me.snoty.backend.utils.bson.decode
import me.snoty.backend.wiring.node.registry.NodeRegistry
import me.snoty.core.node.NodeType
import me.snoty.node.InvalidNodeSettings
import me.snoty.node.NodeSettings
import org.bson.Document
import org.bson.codecs.configuration.CodecRegistry
import org.koin.core.annotation.Single
import kotlin.reflect.KClass

interface NodeSettingsDeserializationService {
	fun deserializeOrInvalid(nodeType: NodeType, nodeSettings: Document): NodeSettings
}

@Single
class NodeSettingsDeserializationServiceImpl(private val nodeRegistry: NodeRegistry, private val codecRegistry: CodecRegistry) : NodeSettingsDeserializationService {
	override fun deserializeOrInvalid(nodeType: NodeType, nodeSettings: Document): NodeSettings =
		tryDeserializeNodeSettings(nodeType, nodeRegistry) {
			codecRegistry.decode(it, nodeSettings)
		}
}

fun tryDeserializeNodeSettings(nodeType: NodeType, nodeRegistry: NodeRegistry, deserialize: (clazz: KClass<out NodeSettings>) -> NodeSettings): NodeSettings {
	val metadata = runCatching { nodeRegistry.getMetadata(nodeType) }.getOrNull()
	val logger = KotlinLogging.logger {}

	fun recover() = runCatching {
		deserialize(InvalidNodeSettings::class)
	}.getOrElse {
		logger.error(it) { "Failed to deserialize to ${InvalidNodeSettings::class} for $nodeType" }
		InvalidNodeSettings()
	}

	if (metadata == null) {
		logger.error { "Failed to get metadata for $nodeType" }
		return recover()
	}

	return runCatching {
		deserialize(metadata.settingsClass)
	}.getOrElse { e ->
		logger.error(e) { "Failed to deserialize to ${metadata.settingsClass} for $nodeType" }
		recover()
	}
}
