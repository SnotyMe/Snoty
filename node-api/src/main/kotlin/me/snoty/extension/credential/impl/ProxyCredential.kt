package me.snoty.extension.credential.impl

import io.ktor.client.*
import kotlinx.serialization.Serializable
import me.snoty.extension.credential.Credential
import me.snoty.extension.credential.RegisterCredential
import me.snoty.extension.schema.DisplayName
import me.snoty.extension.schema.FieldDefaultValue
import me.snoty.utils.http.clone
import me.snoty.utils.http.configureProxy
import me.snoty.utils.http.ProxyConfig as ApiProxyConfig
import me.snoty.utils.http.ProxyType as ApiProxyType

enum class ProxyType {
	@DisplayName("HTTP")
	HTTP,

	@DisplayName("SOCKS")
	SOCKS,
}

@Serializable
@RegisterCredential("Proxy")
data class ProxyCredential(
	val type: ProxyType,
	val host: String,
	@FieldDefaultValue("8080")
	val port: Int,
) : Credential() {
	fun toProxyConfig() = ApiProxyConfig(
		type = when (type) {
			ProxyType.HTTP -> ApiProxyType.HTTP
			ProxyType.SOCKS -> ApiProxyType.SOCKS
		},
		host = host,
		port = port,
	)
}

fun HttpClient.withOptionalProxy(proxyCredential: ProxyCredential?): HttpClient =
	if (proxyCredential != null) this.withProxy(proxyCredential)
	else this

fun HttpClient.withProxy(proxyCredential: ProxyCredential): HttpClient = this.clone {
	configureProxy(proxyCredential.toProxyConfig())
}
