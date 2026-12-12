package me.snoty.backend.config

import me.snoty.extension.config.ConfigWrapper

@ConfigWrapper
data class AntiAbuseConfigWrapper(
    val antiAbuse: AntiAbuseConfig? = null,
)

data class AntiAbuseConfig(
    val contactEmail: String,
)
