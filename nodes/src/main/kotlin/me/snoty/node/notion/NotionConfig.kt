package me.snoty.node.notion

import me.snoty.extension.config.ConfigLoader
import me.snoty.extension.config.load
import org.koin.core.annotation.Single

data class NotionConfig(
	val clientId: String,
	val clientSecret: String,
)

@Single
fun provideNotionHandlerSettings(configLoader: ConfigLoader) = configLoader.load<NotionConfig>("notion")
