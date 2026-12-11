package me.snoty.backend.database.sql

import dev.openfeature.sdk.Client
import me.snoty.extension.config.Environment
import me.snoty.extension.featureflags.LogFeatureFlagsContainer
import me.snoty.extension.featureflags.LogLevelFeatureFlag
import me.snoty.extension.featureflags.logLevelFlag
import org.koin.core.annotation.Single

@Single
class SqlLogFeatureFlags(override val environment: Environment, override val client: Client) : LogFeatureFlagsContainer {
	override val logLevelFeatureFlags: List<LogLevelFeatureFlag> = listOf(
		logLevelFlag("exposed", "Exposed"),
		logLevelFlag("hikaricp", "com.zaxxer.hikari"),
	)
}
