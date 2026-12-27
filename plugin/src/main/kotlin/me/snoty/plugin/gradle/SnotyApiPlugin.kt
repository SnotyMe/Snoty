package me.snoty.plugin.gradle

import me.snoty.plugin.gradle.configuration.impl.KoinConfiguration
import me.snoty.plugin.gradle.configuration.impl.KotlinConfiguration
import org.gradle.api.Plugin
import org.gradle.api.Project

class SnotyApiPlugin : Plugin<Project> {
	override fun apply(target: Project) {
		val configurations = listOf(
			KotlinConfiguration,
			KoinConfiguration,
		)

		configurations.forEach {
			it.configurePlugins(target)
		}

		val versionCatalogContainer = createVersionCatalogContainer(target) ?: return

		configurations.forEach {
			it.configure(target, versionCatalogContainer)
		}
	}
}
