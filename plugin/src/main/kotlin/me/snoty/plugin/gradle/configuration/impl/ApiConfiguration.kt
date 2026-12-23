package me.snoty.plugin.gradle.configuration.impl

import me.snoty.plugin.gradle.VersionCatalogContainer
import me.snoty.plugin.gradle.configuration.Configuration
import me.snoty.plugin.gradle.utils.addSnotyDependency
import org.gradle.api.Project

class ApiConfiguration(
	private val internalDependencies: Boolean,
) : Configuration {
	override fun configure(project: Project, versionCatalog: VersionCatalogContainer) {
		listOf("compileOnly", "testImplementation").forEach { scope ->
			project.addSnotyDependency(scope, internalDependencies, ":extension-api") {
				"me.snoty.extension:extension-api:${versionCatalog.snotyVersion}"
			}
			project.addSnotyDependency(scope, internalDependencies, ":node-api") {
				"me.snoty.extension:node-api:${versionCatalog.snotyVersion}"
			}
		}
	}
}
