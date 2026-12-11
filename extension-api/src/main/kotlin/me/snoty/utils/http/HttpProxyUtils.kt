package me.snoty.backend.utils.http

import com.sksamuel.hoplite.ConfigFailure
import com.sksamuel.hoplite.fp.getOrElse
import io.ktor.client.*
import io.ktor.client.engine.*
import io.ktor.http.*
import me.snoty.extension.config.ConfigException
import me.snoty.extension.config.ConfigLoader
import me.snoty.extension.config.ConfigWrapper
import me.snoty.extension.config.loadConfig
import me.snoty.utils.http.ProxyConfig
import me.snoty.utils.http.ProxyType
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

fun HttpClientConfig<*>.configureProxy(proxyConfig: ProxyConfig) {
	engine {
		val url = URLBuilder().also {
			it.host = proxyConfig.host
			it.port = proxyConfig.port
		}.build()

		proxy = when (proxyConfig.type) {
			ProxyType.HTTP -> ProxyBuilder.http(url)
			ProxyType.SOCKS -> ProxyBuilder.socks(url.host, url.port)
		}
	}
}
