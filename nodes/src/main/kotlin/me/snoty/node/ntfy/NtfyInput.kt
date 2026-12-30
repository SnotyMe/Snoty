package me.snoty.node.ntfy

import kotlinx.serialization.Serializable

@Serializable
data class NtfyInput(
	val topic: String? = null,

	val message: String? = null,
	val title: String? = null,
	val tags: List<String>? = null,
	val priority: Int? = null,
	val click: /* URL */ String? = null,
	val attach: /* URL */ String? = null,
	val icon: String? = null,
	val filename: String? = null,
	@Suppress("PropertyName", "ConstructorParameterNaming") // will be fixed by adding a second model or something at some point
	val sequence_id: String? = null,
)
