package me.snoty.backend.observability

import io.opentelemetry.sdk.common.CompletableResultCode
import io.opentelemetry.sdk.trace.data.SpanData
import io.opentelemetry.sdk.trace.export.SpanExporter
import me.snoty.backend.observability.filter.OtelFilterReply
import me.snoty.backend.observability.filter.OtelSpanFilter

class FilteringSpanExporter(
	private val delegate: SpanExporter,
	private val filters: List<OtelSpanFilter>,
) : SpanExporter by delegate {
	override fun export(data: Collection<SpanData>): CompletableResultCode? {
		val filtered = data.filter {
			val decisions = filters.map { filter -> filter.decide(it) }

			decisions.contains(OtelFilterReply.ACCEPT) || !decisions.contains(OtelFilterReply.DENY)
		}

		return delegate.export(filtered)
	}

	// Kotlin delegation doesn't play well with Java classes
	override fun close() = delegate.close()
}
