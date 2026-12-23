plugins {
	`kotlin-dsl`
	id("snoty.publish-conventions")
	id("snoty.publish-repo-conventions")
}

apply(from = "../version.gradle.kts")
group = "me.snoty.extension"

val snotyInternalPlugin = "snotyInternalPlugin"
val snotyApiPlugin = "snotyApiPlugin"
gradlePlugin {
	plugins {
		create("snotyPlugin") {
			id = "me.snoty.plugin"
			implementationClass = "me.snoty.plugin.gradle.SnotyPlugin"
		}
		create(snotyInternalPlugin) {
			id = "me.snoty.internal-plugin"
			implementationClass = "me.snoty.plugin.gradle.SnotyInternalPlugin"
		}
		create(snotyApiPlugin) {
			id = "me.snoty.api-plugin"
			implementationClass = "me.snoty.plugin.gradle.SnotyApiPlugin"
		}
	}
}

tasks.withType<AbstractPublishToMaven>().configureEach {
	val isInternal = listOf(snotyApiPlugin, snotyInternalPlugin).any {
		name.startsWith("publish${it.replaceFirstChar(Char::uppercaseChar)}")
	}
	onlyIf { !isInternal }
}

dependencies {
	val kotlinVersion = libs.versions.kotlin.get()
	implementation(kotlin("gradle-plugin", version = kotlinVersion))
	implementation("org.jetbrains.kotlin.plugin.serialization:org.jetbrains.kotlin.plugin.serialization.gradle.plugin:${kotlinVersion}")

	implementation("io.insert-koin.compiler.plugin:io.insert-koin.compiler.plugin.gradle.plugin:${libs.versions.koin.plugin.get()}")

	implementation("com.google.devtools.ksp:com.google.devtools.ksp.gradle.plugin:${libs.plugins.ksp.get().version}")

	implementation("com.gradleup.shadow:shadow-gradle-plugin:${libs.plugins.shadow.get().version}")
}
