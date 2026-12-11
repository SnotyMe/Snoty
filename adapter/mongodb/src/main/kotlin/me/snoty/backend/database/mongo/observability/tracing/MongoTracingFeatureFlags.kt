package me.snoty.backend.database.mongo.observability.tracing

import dev.openfeature.sdk.Client
import me.snoty.extension.featureflags.FeatureFlagBoolean
import me.snoty.extension.featureflags.FeatureFlagsContainer
import org.koin.core.annotation.Single

@Single
class MongoTracingFeatureFlags(override val client: Client) : FeatureFlagsContainer {
	val traceQueries by FeatureFlagBoolean("mongo.traceQueries", false)
}
