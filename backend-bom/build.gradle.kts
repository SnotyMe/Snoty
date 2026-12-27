plugins {
	`java-platform`
	id("snoty.publish-repo-conventions")
	id("snoty.publish-conventions")
}

group = "me.snoty.backend"

// the Snoty Gradle plugin uses this to keep these dependencies out of extension jars
val app = configurations.dependencyScope("app")
val appRuntimeClasspath = configurations.resolvable("appRuntimeClasspath") {
	extendsFrom(app.get())
	attributes {
		attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
	}
}

dependencies {
	app(project(":"))
}

configurations.api {
	dependencyConstraints.addAllLater(appRuntimeClasspath.map { classpath ->
		classpath.incoming.resolutionResult.allComponents
			.filter { it.id.isPublished() }
			.mapNotNull { it.moduleVersion }
			.map { project.dependencies.constraints.create("${it.group}:${it.name}:${it.version}") }
	})
}

fun ComponentIdentifier.isPublished() =
	this !is ProjectComponentIdentifier || project(projectPath).pluginManager.hasPlugin("snoty.publish-publication-conventions")

publishing {
	publications.create<MavenPublication>("hostBom") {
		from(components["javaPlatform"])
	}
}
