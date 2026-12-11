package me.snoty.backend.observability

import dev.openfeature.sdk.Client
import me.snoty.extension.featureflags.FeatureFlagBoolean
import me.snoty.extension.featureflags.FeatureFlagsContainer
import org.koin.core.annotation.Single

@Single
class OpenTelemetryFeatureFlags(override val client: Client) : FeatureFlagsContainer {
	// https://github.com/SnotyMe/snoty-backend/issues/169
	val muteJobRunrQueries = FeatureFlagBoolean("otel.muteJobRunrQueries", true)
}
