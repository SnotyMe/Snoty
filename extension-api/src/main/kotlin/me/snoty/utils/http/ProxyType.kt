package me.snoty.utils.http

enum class ProxyType {
    HTTP,
    SOCKS,
}

data class ProxyConfig(
    val type: ProxyType,
    val host: String,
    val port: Int,
)
