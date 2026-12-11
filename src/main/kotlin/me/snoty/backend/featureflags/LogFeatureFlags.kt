package me.snoty.backend.featureflags

import dev.openfeature.sdk.Client
import me.snoty.extension.config.Environment
import me.snoty.extension.featureflags.LogFeatureFlagsContainer
import me.snoty.extension.featureflags.logLevelFlag
import org.koin.core.annotation.Single
import org.slf4j.event.Level

@Single
class LogFeatureFlags(override val environment: Environment, override val client: Client) : LogFeatureFlagsContainer {
	override val logLevelFeatureFlags = listOf(
		logLevelFlag("", "me.snoty"),
		logLevelFlag("root", "root"),
		logLevelFlag("http.client", "io.ktor.client"),
		logLevelFlag("http.server", "io.ktor.server", "io.ktor.auth.jwt"),
		logLevelFlag("koin", "[Koin]", ifDev = Level.INFO),
		logLevelFlag("jobrunr", "org.jobrunr"),
		logLevelFlag("ical4j", "net.fortuna.ical4j"),
	)
}
