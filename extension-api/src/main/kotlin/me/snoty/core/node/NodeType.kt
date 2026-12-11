package me.snoty.core.node

import kotlinx.serialization.Serializable
import org.koin.core.qualifier.named

@JvmInline
@Serializable
value class NodeType(val value: String)

val NodeType.scope
	get() = named(value)
