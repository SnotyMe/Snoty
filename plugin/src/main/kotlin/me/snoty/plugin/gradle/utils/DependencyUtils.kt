package me.snoty.plugin.gradle.utils

import org.gradle.api.Project

fun Project.addSnotyDependency(
	configuration: String,
	internalDependencies: Boolean,
	path: String,
	published: () -> String,
) {
	// node-api applies these conventions itself and must not depend on itself
	if (this.path == path) return

	configurations.named(configuration) {
		dependencies.add(
			if (internalDependencies) project.dependencies.project(mapOf("path" to path))
			else project.dependencies.create(published())
		)
	}
}
