package me.snoty.backend.config

data class Config(
    val server: ServerConfig = ServerConfig(),
    val port: Short = 8080,
    val monitoringPort: Short = 9000,
    val corsHosts: List<String> = emptyList(),
    val antiAbuse: AntiAbuseConfig? = null,
)
