package me.snoty.node.persistence

import me.snoty.utils.bson.checksum
import org.bson.Document

data class EntityState(
	val id: String,
	val state: Document,
	val checksum: Long,
) {
	constructor(id: String, state: Document) : this(id, state, state.checksum())
}
