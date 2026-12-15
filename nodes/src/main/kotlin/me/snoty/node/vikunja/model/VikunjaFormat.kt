package me.snoty.node.vikunja.model

enum class VikunjaFormat {
	HTML,
	MARKDOWN,
	;

	val apiValue = name.lowercase()
}
