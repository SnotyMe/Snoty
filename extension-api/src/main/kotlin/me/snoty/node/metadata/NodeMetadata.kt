package me.snoty.node.metadata

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import me.snoty.core.node.NodeType
import me.snoty.extension.schema.ObjectSchema
import me.snoty.node.NodeSettings
import kotlin.reflect.KClass

@Serializable
data class NodeMetadata(
	val displayName: String,
	val icon: Icon? = null,
	val type: NodeType,
	val stereotype: NodeStereotype,
	val settings: ObjectSchema,
	// previously threw an error, but since we deserialize this AND remain compatible, we need to keep this
	@Transient
	val settingsClass: KClass<out NodeSettings> = NodeSettings::class,
	val input: ObjectSchema?,
	val output: ObjectSchema?,
)

enum class NodeStereotype(
	val logOutput: Boolean,
) {
	TRIGGER(
		logOutput = true,
	),
	START(
		logOutput = true,
	),
	MIDDLE(
		logOutput = true,
	),
	END(
		logOutput = false,
	),
}
