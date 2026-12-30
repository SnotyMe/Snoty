package me.snoty.backend.database.sql

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.turbo.TurboFilter
import ch.qos.logback.core.spi.FilterReply
import org.koin.core.annotation.Single
import org.slf4j.Marker

@Single
class SqlLogFilter : TurboFilter() {
	override fun decide(
		marker: Marker?,
		logger: Logger?,
		level: Level?,
		format: String?,
		params: Array<out Any?>?,
		t: Throwable?,
	): FilterReply = when {
		format?.contains("ALTER TABLE is not supported in SQLite") == true -> FilterReply.DENY
		else -> FilterReply.NEUTRAL
	}
}
