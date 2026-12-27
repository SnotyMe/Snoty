package me.snoty.backend.observability.filter

import io.opentelemetry.api.common.Attributes
import io.opentelemetry.api.trace.SpanKind
import io.opentelemetry.context.Context
import io.opentelemetry.sdk.trace.data.LinkData
import io.opentelemetry.sdk.trace.data.SpanData

interface OtelSpanFilter {
	fun decide(
		parentContext: Context,
		traceId: String,
		name: String,
		spanKind: SpanKind,
		attributes: Attributes,
		parentLinks: List<LinkData?>,
	): OtelFilterReply = OtelFilterReply.NEUTRAL

	fun decide(span: SpanData): OtelFilterReply = OtelFilterReply.NEUTRAL
}
