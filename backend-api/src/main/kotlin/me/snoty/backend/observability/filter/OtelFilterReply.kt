package me.snoty.backend.observability.filter

/**
 * Inspired by [ch.qos.logback.core.spi.FilterReply]
 */
enum class OtelFilterReply {
	DENY,
	NEUTRAL,
	ACCEPT,
}
