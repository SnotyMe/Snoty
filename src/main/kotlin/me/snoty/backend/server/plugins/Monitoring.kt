package me.snoty.backend.server.plugins

import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.filter.Filter
import ch.qos.logback.core.spi.FilterReply
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.http.content.isStaticContent
import io.ktor.server.metrics.micrometer.MicrometerMetrics
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.callid.CallId
import io.ktor.server.plugins.callid.callIdMdc
import io.ktor.server.plugins.callid.generate
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.request.ApplicationRequest
import io.ktor.server.request.accept
import io.ktor.server.request.httpMethod
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.micrometer.core.instrument.MeterRegistry
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry
import io.opentelemetry.api.OpenTelemetry
import io.opentelemetry.instrumentation.ktor.v3_0.KtorServerTelemetry
import me.snoty.backend.server.ServerConfig
import me.snoty.backend.server.monitoring.ServerSpanFilter
import me.snoty.extension.config.Environment
import me.snoty.extension.injection.getFromAllScopes
import org.koin.core.Koin
import org.koin.core.annotation.Single
import org.slf4j.event.Level
import ch.qos.logback.classic.Level as LogbackLevel

fun Application.configureMonitoring(koin: Koin, config: ServerConfig, openTelemetry: OpenTelemetry, meterRegistry: MeterRegistry) {
	install(MicrometerMetrics) {
		registry = meterRegistry
	}
	install(CallLogging) {
		level = Level.INFO
		// doesn't play nicely with OpenTelemetry and the custom color log format in dev
		disableDefaultColors()
		disableForStaticContent()
		callIdMdc("call-id")
		filter { call ->
			call.request.httpMethod != HttpMethod.Options && !call.request.isEventStream()
		}
	}
	install(KtorServerTelemetry) {
		setOpenTelemetry(openTelemetry)

		attributesExtractor {
			onStart {
				if (request.isEventStream()) attributes.put(ServerSpanFilter.EVENT_STREAM, true)
			}

			onEnd {
				if (request.call.isStaticContent()) attributes.put(ServerSpanFilter.STATIC_CONTENT, true)
			}
		}
	}
	install(CallId) {
		header(HttpHeaders.XRequestId)
		verify { callId: String ->
			callId.isNotEmpty()
		}
		// generate if not set already
		@Suppress("detekt:MagicNumber")
		generate(10, dictionary = "abcdefghijklmnopqrstuvwxyz0123456789")
	}

	embeddedServer(Netty, port = config.monitoringPort.toInt()) {
		routing {
			get("/hello") {
				call.respond(HttpStatusCode.NoContent)
			}
			if (meterRegistry is PrometheusMeterRegistry) {
				get("/metrics") {
					call.respond(meterRegistry.scrape())
				}
			}
		}

		configureActuator(koin.getFromAllScopes(), koin.getFromAllScopes())
	}.start(wait = false)
}

@Single
class MonitoringServerFilter(environment: Environment) : Filter<ILoggingEvent>() {
	private val isDev = environment.isDev()

	override fun decide(event: ILoggingEvent): FilterReply {
		if (!isDev) {
			return FilterReply.NEUTRAL
		}

		return when {
			LogbackLevel.TRACE == event.level && event.formattedMessage.contains("Trace for [metrics]") -> FilterReply.DENY
			else -> FilterReply.NEUTRAL
		}
	}
}

private fun ApplicationRequest.isEventStream(): Boolean =
	accept() == ContentType.Text.EventStream.toString()
