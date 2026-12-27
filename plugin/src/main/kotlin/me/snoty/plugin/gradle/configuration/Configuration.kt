package me.snoty.plugin.gradle.configuration

import me.snoty.plugin.gradle.VersionCatalogContainer
import org.gradle.api.Project

interface Configuration {
	fun configurePlugins(project: Project) = Unit

	fun configure(project: Project, versionCatalog: VersionCatalogContainer) = Unit
}
