package me.snoty.utils.http

import io.ktor.client.*
import io.ktor.client.engine.*
import io.ktor.http.*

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
