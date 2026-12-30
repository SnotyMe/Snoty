package me.snoty.backend.observability

import io.opentelemetry.api.common.Attributes
import io.opentelemetry.api.trace.SpanKind
import io.opentelemetry.context.Context
import io.opentelemetry.sdk.common.CompletableResultCode
import io.opentelemetry.sdk.trace.data.LinkData
import io.opentelemetry.sdk.trace.samplers.Sampler
import io.opentelemetry.sdk.trace.samplers.SamplingResult
import me.snoty.backend.observability.filter.OtelFilterReply
import me.snoty.backend.observability.filter.OtelSpanFilter

class FilteringSampler(
	private val delegate: Sampler,
	private val filters: List<OtelSpanFilter>,
) : Sampler by delegate {
	override fun shouldSample(
		parentContext: Context,
		traceId: String,
		name: String,
		spanKind: SpanKind,
		attributes: Attributes,
		parentLinks: List<LinkData?>,
	): SamplingResult? {
		val decisions = filters.map {
			it.decide(parentContext, traceId, name, spanKind, attributes, parentLinks)
		}

		return when {
			decisions.contains(OtelFilterReply.ACCEPT) || !decisions.contains(OtelFilterReply.DENY) ->
				delegate.shouldSample(parentContext, traceId, name, spanKind, attributes, parentLinks)

			else -> SamplingResult.drop()
		}
	}

	// Kotlin delegation doesn't play well with Java classes
	override fun shutdown(): CompletableResultCode? = delegate.shutdown()
	override fun close() = delegate.close()
}
