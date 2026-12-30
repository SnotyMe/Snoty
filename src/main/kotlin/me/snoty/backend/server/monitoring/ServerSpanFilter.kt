package me.snoty.backend.server.monitoring

import io.ktor.http.HttpMethod
import io.opentelemetry.api.common.AttributeKey
import io.opentelemetry.api.common.Attributes
import io.opentelemetry.api.trace.SpanKind
import io.opentelemetry.context.Context
import io.opentelemetry.sdk.trace.data.LinkData
import io.opentelemetry.sdk.trace.data.SpanData
import io.opentelemetry.semconv.HttpAttributes
import me.snoty.backend.observability.filter.OtelFilterReply
import me.snoty.backend.observability.filter.OtelSpanFilter
import org.koin.core.annotation.Single

@Single
class ServerSpanFilter : OtelSpanFilter {
	override fun decide(
		parentContext: Context,
		traceId: String,
		name: String,
		spanKind: SpanKind,
		attributes: Attributes,
		parentLinks: List<LinkData?>,
	): OtelFilterReply = when {
		attributes.get(EVENT_STREAM) == true -> OtelFilterReply.DENY

		attributes.get(HttpAttributes.HTTP_REQUEST_METHOD)
			.contentEquals(HttpMethod.Options.value, true) -> OtelFilterReply.DENY

		else -> OtelFilterReply.NEUTRAL
	}

	override fun decide(span: SpanData): OtelFilterReply = when {
		span.attributes.get(STATIC_CONTENT) == true -> OtelFilterReply.DENY
		else -> OtelFilterReply.NEUTRAL
	}

	companion object {
		val STATIC_CONTENT: AttributeKey<Boolean> = AttributeKey.booleanKey("snoty.http.static_content")
		val EVENT_STREAM: AttributeKey<Boolean> = AttributeKey.booleanKey("snoty.http.event_stream")
	}
}
