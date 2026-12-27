package me.snoty.plugin.gradle.configuration.impl

import me.snoty.plugin.gradle.VersionCatalogContainer
import me.snoty.plugin.gradle.configuration.Configuration
import org.gradle.api.Project
import org.gradle.kotlin.dsl.named
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

object KtorConfiguration : Configuration {
	override fun configure(project: Project, versionCatalog: VersionCatalogContainer) {
		project.dependencies.add(
			"kotlinCompilerPluginClasspath",
			// in the Snoty monorepo, the Ktor catalog is a dedicated one, with the library under `compilerPlugin`
			versionCatalog.getLibrary("ktor.compilerPlugin", "compilerPlugin"),
		)

		project.tasks.named<KotlinJvmCompile>("compileKotlin") {
			compilerOptions {
				freeCompilerArgs.addAll(
					"-P", "plugin:io.ktor.ktor-compiler-plugin:openApiEnabled=true",
					"-P", "plugin:io.ktor.ktor-compiler-plugin:openApiCodeInference=true",
					"-P", "plugin:io.ktor.ktor-compiler-plugin:openApiOnlyCommented=false"
				)
			}
		}
	}
}
