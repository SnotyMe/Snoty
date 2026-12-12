package me.snoty.extension.config

data class Config(
    val applicationMode: ApplicationMode = ApplicationMode.FULLSTACK,
    val environment: Environment = Environment.PRODUCTION,
    val publicHost: String,
    val frontendUrl: String =
        if (applicationMode.withFrontend) "${publicHost}/"
        else error("frontendUrl must be configured when running in Backend mode"),
)
