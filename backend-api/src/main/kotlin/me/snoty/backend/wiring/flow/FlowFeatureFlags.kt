package me.snoty.backend.wiring.flow

import dev.openfeature.sdk.Client
import me.snoty.extension.featureflag.FeatureFlagBoolean
import me.snoty.extension.featureflag.FeatureFlagsContainer
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Single

@Single
class FlowFeatureFlags(@Provided override val client: Client) : FeatureFlagsContainer {
	val traceConfig by FeatureFlagBoolean("flow.traceConfig", false)
	val traceInput by FeatureFlagBoolean("flow.traceInput", false)
}
