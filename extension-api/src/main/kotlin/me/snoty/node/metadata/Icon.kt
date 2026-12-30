package me.snoty.node.metadata

import kotlinx.serialization.Serializable
import me.snoty.node.Icon as IconAnnotation

@Serializable
data class Icon(
	val name: String,
	val color: String? = null,
) {
	companion object {
		fun of(icon: IconAnnotation) = Icon(
			name = icon.name,
			color = icon.color.takeIf(String::isNotEmpty),
		)
	}
}
