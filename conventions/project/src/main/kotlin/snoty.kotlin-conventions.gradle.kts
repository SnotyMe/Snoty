import kotlin.jvm.optionals.getOrNull

plugins {
	kotlin("jvm")
	id("org.jetbrains.kotlinx.kover")
	id("dev.detekt")
}

dependencies {
	val libs = project.rootProject.extensions
		.getByType<VersionCatalogsExtension>()
		.named("libs")

	val detektVersion = libs
		.findPlugin("detekt")
		.getOrNull()
		?.orNull
		?.version
		?: throw IllegalStateException("No detekt version")

	detektPlugins("dev.detekt:detekt-rules-ktlint-wrapper:$detektVersion")
}

kover {
	merge {
		allProjects()
	}
	currentProject {
		sources {
			includedSourceSets.add(sourceSets.main.name)
		}
	}
}

detekt {
	config.setFrom(listOfNotNull(
		"$rootDir/detekt.yml",
		file("$projectDir/detekt.yml").takeIf(File::exists),
	))

	buildUponDefaultConfig = true

	source.setFrom("src/main/kotlin")
}
