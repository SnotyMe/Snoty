package me.snoty.plugin.gradle.configuration.impl

import me.snoty.plugin.gradle.VersionCatalogContainer
import me.snoty.plugin.gradle.configuration.Configuration
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.koin.compiler.plugin.KoinGradleExtension

object KoinConfiguration : Configuration {
	override fun configurePlugins(project: Project) {
		project.pluginManager.apply("io.insert-koin.compiler.plugin")

		project.extensions.configure<KoinGradleExtension> {
			userLogs.set(System.getenv("KOIN_USER_LOGS") == "true")
			debugLogs.set(System.getenv("KOIN_DEBUG_LOGS") == "true")
			compileSafety.set(false) // not viable with how dynamic Snoty's service registration is
		}
	}

	override fun configure(project: Project, versionCatalog: VersionCatalogContainer) {
		project.dependencies.add("compileOnly", versionCatalog.getLibrary("koin.core"))
		project.dependencies.add("compileOnly", versionCatalog.getLibrary("koin.ktor"))
		project.dependencies.add("compileOnly", versionCatalog.getLibrary("koin.annotations"))
	}
}
