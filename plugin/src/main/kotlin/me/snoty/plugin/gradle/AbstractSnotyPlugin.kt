package me.snoty.plugin.gradle

import me.snoty.plugin.gradle.configuration.impl.*
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.create

open class AbstractSnotyPlugin(private val internal: Boolean = false) : Plugin<Project> {
	override fun apply(target: Project) {
		val extension = target.extensions.create<SnotyExtension>("snoty")

		val configurations = listOfNotNull(
			KotlinConfiguration,
			ApiConfiguration(internal),
			KoinConfiguration,
			KspConfiguration(internal),
			KtorConfiguration,
			ShadowConfiguration.takeUnless { internal },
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
