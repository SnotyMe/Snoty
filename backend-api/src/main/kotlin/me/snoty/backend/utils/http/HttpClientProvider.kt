package me.snoty.backend.utils.http

import io.ktor.client.*
import io.ktor.client.engine.okhttp.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.opentelemetry.api.OpenTelemetry
import io.opentelemetry.instrumentation.api.instrumenter.SpanNameExtractor
import io.opentelemetry.instrumentation.ktor.v3_0.KtorClientTelemetry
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
	private val metadata: NodeMetadata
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
					nodeId != null -> it.replace("@", "+${nodeId}@")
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
