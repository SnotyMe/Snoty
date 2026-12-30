package me.snoty.backend.server

import me.snoty.extension.config.ConfigLoader
import me.snoty.extension.config.ConfigWrapper
import me.snoty.extension.config.load
import org.koin.core.annotation.Single

@Suppress("detekt:MagicNumber")
data class ServerConfig(
	val port: Short = 8080,
	val corsHosts: List<String> = emptyList(),
	val monitoringPort: Short = 9000,
	val maxHeaderSize: Int = 4096 * 4,
	val openApi: OpenApiConfig = OpenApiConfig(),
)

data class OpenApiConfig(
	/**
	 * Dev: true
	 * Prod: false
	 */
	val enabled: Boolean? = null,
	/**
	 * Dev: false
	 * Prod: true
	 */
	val authorized: Boolean? = null,
)

@ConfigWrapper
internal data class ServerConfigWrapper(
	val server: ServerConfig = ServerConfig(),
)

@Single
fun provideServerConfig(configLoader: ConfigLoader): ServerConfig =
	configLoader.load<ServerConfigWrapper>(null).server
