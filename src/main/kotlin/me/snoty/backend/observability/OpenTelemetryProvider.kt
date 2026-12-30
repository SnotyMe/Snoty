package me.snoty.backend.observability

import io.github.oshai.kotlinlogging.KotlinLogging
import io.opentelemetry.api.OpenTelemetry
import io.opentelemetry.api.common.Attributes
import io.opentelemetry.instrumentation.logback.appender.v1_0.OpenTelemetryAppender
import io.opentelemetry.sdk.autoconfigure.AutoConfiguredOpenTelemetrySdk
import io.opentelemetry.sdk.resources.Resource
import io.opentelemetry.semconv.ServiceAttributes
import me.snoty.backend.build.BuildInfo
import me.snoty.extension.injection.getFromAllScopes
import org.koin.core.Koin
import org.koin.core.annotation.Single

@Single(binds = [OpenTelemetry::class])
fun provideOpenTelemetry(koin: Koin, config: OtelConfig, buildInfo: BuildInfo): OpenTelemetry {
	val logger = KotlinLogging.logger {}

	val metadata = Resource.create(
		@Suppress("ArgumentListWrapping") // pair-wise
		Attributes.of(
			ServiceAttributes.SERVICE_NAME, buildInfo.application,
			ServiceAttributes.SERVICE_VERSION, buildInfo.version,
		),
	)

	val openTelemetry = getManualOpenTelemetry(koin, config, metadata)
		?: run {
			logger.debug { "No manual OpenTelemetry instance set up, auto configuring..." }
			getAutoConfiguredOpenTelemetry(koin, metadata)
		}

	OpenTelemetryAppender.install(openTelemetry)

	logger.debug { "OpenTelemetry initialized!" }

	return openTelemetry
}

private fun getAutoConfiguredOpenTelemetry(koin: Koin, metadata: Resource) = AutoConfiguredOpenTelemetrySdk.builder()
	.addPropertiesSupplier {
		mapOf(
			"otel.sdk.disabled" to "false",
			"otel.traces.exporter" to "none",
			"otel.metrics.exporter" to "none",
			"otel.logs.exporter" to "none",
		)
	}
	.addResourceCustomizer { resource, _ ->
		resource.merge(metadata).apply {
			KotlinLogging.logger {}.debug { "Created resource for OpenTelemetry: $this" }
		}
	}
	.addSamplerCustomizer { sampler, _ ->
		FilteringSampler(sampler, koin.getFromAllScopes())
	}
	.addSpanExporterCustomizer { exporter, _ ->
		FilteringSpanExporter(exporter, koin.getFromAllScopes())
	}
	.build()
	.openTelemetrySdk
