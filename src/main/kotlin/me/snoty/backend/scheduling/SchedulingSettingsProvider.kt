package me.snoty.backend.scheduling

import me.snoty.extension.config.ConfigLoader
import me.snoty.extension.config.ConfigWrapper
import me.snoty.extension.config.load
import org.koin.core.annotation.Single

@ConfigWrapper
data class SchedulingSettingsWrapper(
	val scheduling: SchedulingSettings = SchedulingSettings(),
)

@Single
fun provideSchedulingSettings(configLoader: ConfigLoader) =
	configLoader.load<SchedulingSettingsWrapper>(null).scheduling
