plugins {
	`kotlin-dsl`
	alias(libs.plugins.kotlin.serialization)
}

apply(from = "../../version.gradle.kts")

dependencies {
	implementation(kotlin("gradle-plugin"))
	implementation(kotlin("serialization"))
	libs.versions.openapi.generator.get().let { version ->
		implementation("org.openapi.generator:org.openapi.generator.gradle.plugin:$version")
	}
}
