package me.snoty.backend.featureflag

import me.snoty.extension.adapter.Adapter

interface FeatureFlagsAdapter : Adapter {
	companion object {
		const val CONFIG_GROUP = "featureFlags"
	}
}
