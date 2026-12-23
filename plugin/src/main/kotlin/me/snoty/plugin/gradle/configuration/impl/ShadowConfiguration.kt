package me.snoty.plugin.gradle.configuration.impl

import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar.Companion.shadowJar
import me.snoty.plugin.gradle.VersionCatalogContainer
import me.snoty.plugin.gradle.configuration.Configuration
import org.gradle.api.Project
import org.gradle.api.artifacts.component.ModuleComponentSelector
import org.gradle.api.file.DuplicatesStrategy
import org.gradle.jvm.tasks.Jar
import org.gradle.kotlin.dsl.named

private const val BOM_GROUP = "me.snoty.backend"
private const val BOM_NAME = "backend-bom"

object ShadowConfiguration : Configuration {
	override fun configurePlugins(project: Project) {
		project.pluginManager.apply("com.gradleup.shadow")
	}

	override fun configure(project: Project, versionCatalog: VersionCatalogContainer) {
		project.dependencies.add("implementation", project.dependencies.enforcedPlatform("${BOM_GROUP}:${BOM_NAME}:${versionCatalog.snotyVersion}"))

		val providedModules = project.configurations.named("runtimeClasspath").map { classpath ->
			classpath.incoming.resolutionResult.allDependencies
				.filter { it.isConstraint && it.from.moduleVersion?.module.toString() == "$BOM_GROUP:$BOM_NAME" }
				.mapNotNullTo(sortedSetOf()) { (it.requested as? ModuleComponentSelector)?.moduleIdentifier?.toString() }
		}

		project.tasks.named<Jar>("jar") {
			archiveClassifier.set("nodeps")
			finalizedBy(project.tasks.shadowJar)
		}

		project.tasks.shadowJar.configure {
			archiveClassifier.set("") // remove "-all"

			// all extensions share one classpath, so the prefix must be unique per extension
			relocationPrefix.set("${project.group}.deps")
			enableAutoRelocation.set(true)

			mergeServiceFiles()
			duplicatesStrategy = DuplicatesStrategy.INCLUDE

			inputs.property("snotyProvidedModules", providedModules)
			dependencies {
				exclude {
					"${it.moduleGroup}:${it.moduleName}" in providedModules.get()
				}
			}
		}
	}
}
