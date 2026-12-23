apply(from = "gradle/repositories.gradle.kts")

plugins {
	id("org.gradle.toolchains.foojay-resolver-convention") version "0.10.0"
}

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")
rootProject.name = "snoty-backend"

fun listRootDirsIn(dir: String) =
	File(rootDir, dir)
		.listFiles()!!
		.filter { it.resolve("build.gradle.kts").exists() }

include("extension-api")
include("node-api")
include("backend-api")
include("backend-bom")
include("processor")
include("nodes")

listRootDirsIn("adapter")
	.forEach {
		include(":adapter:${it.name}")

		listRootDirsIn("adapter/${it.name}")
			.forEach { subdir ->
				val subprojectName = ":adapter:${it.name}:${subdir.name}"
				include(subprojectName)
				project(subprojectName).name = "${it.name}-${subdir.name}"
			}
	}

includeBuild("plugin")
listRootDirsIn("conventions")
	.forEach {
		includeBuild("conventions/${it.name}") {
			name = "conventions-${it.name}"
		}
	}
