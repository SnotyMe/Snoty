package me.snoty.backend.config

import me.snoty.extension.config.ConfigLoader
import me.snoty.extension.config.load
import org.koin.core.annotation.Single

@Single
fun provideAntiAbuseConfig(configLoader: ConfigLoader): AntiAbuseConfigWrapper =
	configLoader.load(null)
