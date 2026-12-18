package me.snoty.backend.server.plugins

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.http.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.plugins.defaultheaders.*
import io.ktor.server.plugins.forwardedheaders.*
import io.ktor.server.sse.*
import me.snoty.backend.server.ServerConfig
import me.snoty.extension.config.Config
import me.snoty.extension.config.Environment

fun Application.configureHTTP(environment: Environment, config: Config, serverConfig: ServerConfig) {
	install(ForwardedHeaders) // WARNING: for security, do not include this if not behind a reverse proxy
	install(XForwardedHeaders) // WARNING: for security, do not include this if not behind a reverse proxy
	install(DefaultHeaders) {
		header("X-Engine", "Ktor")
	}
	install(CORS) {
		// hosts
		if (environment.isDev()) anyHost()
		serverConfig.corsHosts.forEach(::allowHost)
		allowHost(Url(config.frontendUrl).host)

		// methods
		HttpMethod.DefaultMethods.forEach(::allowMethod)

		// headers
		allowHeader(HttpHeaders.Authorization)
		allowHeader(HttpHeaders.ContentType)

		// credentials
		allowCredentials = true
	}
	install(HttpRequestLifecycle) {
		cancelCallOnClose = true
	}
	install(SSE)
}
