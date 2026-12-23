package me.snoty.plugin.gradle.configuration.impl

import me.snoty.plugin.gradle.configuration.Configuration
import org.gradle.api.Project

object KotlinConfiguration : Configuration {
	override fun configurePlugins(project: Project) {
		project.pluginManager.apply("org.jetbrains.kotlin.jvm")
		project.pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")
	}
}
