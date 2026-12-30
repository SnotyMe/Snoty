package me.snoty.backend.server

import io.ktor.server.application.Application
import io.ktor.server.application.serverConfig
import io.ktor.server.engine.EngineConnectorBuilder
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.micrometer.core.instrument.MeterRegistry
import io.netty.handler.codec.http.HttpServerCodec
import io.opentelemetry.api.OpenTelemetry
import kotlinx.serialization.json.Json
import me.snoty.backend.authentication.AuthenticationProvider
import me.snoty.backend.server.plugins.configureFrontend
import me.snoty.backend.server.plugins.configureHTTP
import me.snoty.backend.server.plugins.configureMonitoring
import me.snoty.backend.server.plugins.configureRouting
import me.snoty.backend.server.plugins.configureSerialization
import me.snoty.backend.server.routing.addResources
import me.snoty.extension.config.Config
import org.koin.core.Koin
import org.koin.core.annotation.Single
import org.koin.ktor.plugin.setKoin

@Single
class KtorServer(
	private val koin: Koin,
	private val config: Config,
	private val serverConfig: ServerConfig,
	private val openTelemetry: OpenTelemetry,
	private val metricsRegistry: MeterRegistry,
	private val json: Json,
	private val authenticationProvider: AuthenticationProvider,
) {
	fun start(wait: Boolean) {
		embeddedServer(
			Netty,
			serverConfig {
				watchPaths = listOf("classes", "resources")
				module { installModules() }
			},
		) {
			connectors += EngineConnectorBuilder().apply {
				port = serverConfig.port.toInt()
				host = "0.0.0.0"
			}
			httpServerCodec = {
				HttpServerCodec(
					/* maxInitialLineLength = */ maxInitialLineLength,
					/* maxHeaderSize = */ serverConfig.maxHeaderSize,
					/* maxChunkSize = */ maxChunkSize,
				)
			}
		}.start(wait = wait)
	}

	private fun Application.installModules() {
		setKoin(koin)
		configureMonitoring(koin, serverConfig, openTelemetry, metricsRegistry)
		configureHTTP(config.environment, config, serverConfig)
		authenticationProvider.configureKtor(this)
		configureSerialization(json)
		configureRouting(config)
		if (config.applicationMode.withFrontend) configureFrontend()
		addResources(koin.getAll())
	}
}
