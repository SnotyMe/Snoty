package me.snoty.node.todoist

import me.snoty.extension.config.ConfigLoader
import me.snoty.extension.config.load
import org.koin.core.annotation.Single

data class TodoistConfig(
	val clientId: String,
	val clientSecret: String,
)

@Single
fun provideTodoistHandlerSettings(configLoader: ConfigLoader) = configLoader.load<TodoistConfig>("todoist")
