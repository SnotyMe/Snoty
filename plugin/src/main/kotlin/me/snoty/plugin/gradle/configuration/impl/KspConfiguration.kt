package me.snoty.plugin.gradle.configuration.impl

import me.snoty.plugin.gradle.VersionCatalogContainer
import me.snoty.plugin.gradle.configuration.Configuration
import me.snoty.plugin.gradle.utils.addSnotyDependency
import org.gradle.api.Project

class KspConfiguration(
	private val internalDependencies: Boolean,
) : Configuration {
	override fun configurePlugins(project: Project) {
		project.plugins.apply("com.google.devtools.ksp")
	}

	override fun configure(project: Project, versionCatalog: VersionCatalogContainer) {
		project.addSnotyDependency("ksp", internalDependencies, ":processor") {
			"me.snoty.extension:processor:${versionCatalog.snotyVersion}"
		}
	}
}
