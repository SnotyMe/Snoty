package me.snoty.backend.utils.http

import me.snoty.extension.config.ConfigWrapper
import me.snoty.utils.http.ProxyConfig

@ConfigWrapper
data class DefaultProxyWrapper(val defaultProxy: ProxyConfig?)
