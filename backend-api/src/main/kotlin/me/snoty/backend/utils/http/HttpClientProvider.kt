package me.snoty.backend.utils.http

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.DefaultRequest
import io.ktor.client.plugins.UserAgent
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.header
import io.ktor.client.utils.unwrapCancellationException
import io.ktor.http.HttpHeaders
import io.ktor.http.hostWithPort
import io.ktor.serialization.kotlinx.json.json
import io.opentelemetry.api.OpenTelemetry
import io.opentelemetry.instrumentation.api.instrumenter.ErrorCauseExtractor
import io.opentelemetry.instrumentation.api.instrumenter.SpanNameExtractor
import io.opentelemetry.instrumentation.ktor.common.v2_0.internal.KtorBuilderUtil
import io.opentelemetry.instrumentation.ktor.v3_0.KtorClientTelemetry
import io.opentelemetry.instrumentation.ktor.v3_0.KtorClientTelemetryBuilder
import me.snoty.backend.build.BuildInfo
import me.snoty.backend.config.AntiAbuseConfigWrapper
import me.snoty.backend.logging.KMDC
import me.snoty.backend.utils.BaseSnotyJson
import me.snoty.extension.observability.NODE_ID
import me.snoty.node.metadata.NodeMetadata
import me.snoty.utils.http.NodeHttpErrorHandling
import me.snoty.utils.http.configureProxy
import org.koin.core.annotation.Factory

@Factory
class NodeHttpClientConfigurer(
	private val openTelemetry: OpenTelemetry,
	private val defaultProxyWrapper: DefaultProxyWrapper,
	private val buildInfo: BuildInfo,
	private val config: AntiAbuseConfigWrapper,
	private val metadata: NodeMetadata,
) {
	fun configure(client: HttpClientConfig<*>) = client.apply {
		configureBase(openTelemetry)

		defaultProxyWrapper.defaultProxy?.let {
			configureProxy(it)
		}

		install(NodeHttpErrorHandling) {
			failureDomain = metadata.type.value
			displayName = metadata.displayName
		}

		install(UserAgent) {
			agent = "Snoty/${buildInfo.version}"
		}

		install(DefaultRequest) {
			val nodeId = KMDC.get(NODE_ID)
			nodeId?.let { header(HttpHeaders.XSnotyNodeId, it) }

			val contactEmail = config.antiAbuse?.contactEmail
			contactEmail?.let {
				val mail = when {
					nodeId != null -> it.replace("@", "+$nodeId@")
					else -> it
				}
				header(HttpHeaders.From, mail)
			}

			header(HttpHeaders.XSnoty, true)
		}
	}
}

/**
 * Provides an opinionated Ktor [HttpClient] for Node Handlers.
 *
 * Includes out-of-the-box support for Tracing and Serialization using [BaseSnotyJson]
 *
 * Prefer to utilize this function if you need http client functionality as this will guarantee the best compatibility and observability.
 */
@Factory
fun provideHttpClient(configurer: NodeHttpClientConfigurer) = HttpClient(OkHttp) {
	configurer.configure(this)
}

fun HttpClientConfig<*>.configureBase(openTelemetry: OpenTelemetry) {
	// IMPORTANT: this may be changed by the user if failures are expected and handled explicitly
	expectSuccess = true

	install(KtorClientTelemetry) {
		setOpenTelemetry(openTelemetry)
		otelExceptionWrappingWorkaround()
		spanNameExtractor {
			SpanNameExtractor {
				"${it.method.value} ${it.url.hostWithPort}${it.url.encodedPath}"
			}
		}
	}

	install(ContentNegotiation) {
		json(BaseSnotyJson)
	}
}

/**
 * Workaround that replaces Otel's default ErrorCauseExtractor to delegate to the default after unwrapping Coroutine Cancellation Exceptions first
 *
 * This is necessary because using `expectSuccess = true` will fail, with Otel using the raw exception rather than the actual, underlying one
 */
private fun KtorClientTelemetryBuilder.otelExceptionWrappingWorkaround() {
	KtorBuilderUtil.clientBuilderExtractor(this).setBuilderCustomizer { builder ->
		builder.setErrorCauseExtractor { error ->
			ErrorCauseExtractor.getDefault().extract(error.unwrapCancellationException())
		}
	}
}
