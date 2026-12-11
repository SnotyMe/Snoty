package me.snoty.backend.wiring.flow

import dev.openfeature.sdk.Client
import me.snoty.extension.featureflags.FeatureFlagBoolean
import me.snoty.extension.featureflags.FeatureFlagLong
import me.snoty.extension.featureflags.FeatureFlagsContainer
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single
import kotlin.time.Duration.Companion.days

@Single
class FlowFeatureFlags(@Provided override val client: Client) : FeatureFlagsContainer {
	val traceConfig by FeatureFlagBoolean("flow.traceConfig", false)
	val traceInput by FeatureFlagBoolean("flow.traceInput", false)
	val expirationSeconds by FeatureFlagLong("flow.expirationSeconds", 7.days.inWholeSeconds)
}
