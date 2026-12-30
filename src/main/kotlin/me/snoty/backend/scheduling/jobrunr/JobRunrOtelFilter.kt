package me.snoty.backend.scheduling.jobrunr

import dev.openfeature.sdk.Client
import io.opentelemetry.api.common.Attributes
import io.opentelemetry.api.trace.SpanKind
import io.opentelemetry.context.Context
import io.opentelemetry.sdk.trace.data.LinkData
import me.snoty.backend.featureflag.FeatureFlagChangeListener
import me.snoty.backend.observability.filter.OtelFilterReply
import me.snoty.backend.observability.filter.OtelSpanFilter
import me.snoty.extension.featureflag.FeatureFlagBoolean
import me.snoty.extension.featureflag.FeatureFlagsContainer
import me.snoty.extension.observability.DB_SQL_TABLE
import org.koin.core.annotation.Single

@Single
class JobRunrOtelFilter(
	override val client: Client,
) : FeatureFlagsContainer, OtelSpanFilter {
	@Volatile
	private var shouldTrace: Boolean = false

	init {
		val traceFlag = FeatureFlagBoolean("jobrunr.trace", false)
		FeatureFlagChangeListener(client, traceFlag, initialFire = true) {
			shouldTrace = it
		}.registerListener()
	}

	override fun decide(
		parentContext: Context,
		traceId: String,
		name: String,
		spanKind: SpanKind,
		attributes: Attributes,
		parentLinks: List<LinkData?>,
	): OtelFilterReply = when {
		attributes[DB_SQL_TABLE]?.contains("jobrunr") == true ->
			if (shouldTrace) OtelFilterReply.ACCEPT else OtelFilterReply.DENY

		else -> OtelFilterReply.NEUTRAL
	}
}
