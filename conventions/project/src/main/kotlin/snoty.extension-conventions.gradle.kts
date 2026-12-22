plugins {
	kotlin("jvm")
	id("com.google.devtools.ksp")
}

apply(plugin = "org.jetbrains.kotlin.plugin.serialization")
apply(plugin = "org.jetbrains.kotlinx.kover")

fun VersionCatalog.getLibrary(name: String) =
	findLibrary(name).get().get()
fun VersionCatalog.getModule(name: String) =
	getLibrary(name).module

dependencies {
	implementation(project(":extension-api"))
	ksp(project(":processor"))

	val ktorLibs = project.rootProject.extensions
		.getByType<VersionCatalogsExtension>()
		.named("ktorLibs")

	kotlinCompilerPluginClasspath(ktorLibs.getLibrary("compilerPlugin"))
}

tasks.test {
	useJUnitPlatform()
}

tasks.compileKotlin.configure {
	compilerOptions {
		freeCompilerArgs.addAll(
			"-P", "plugin:io.ktor.ktor-compiler-plugin:openApiEnabled=true",
			"-P", "plugin:io.ktor.ktor-compiler-plugin:openApiCodeInference=true",
			"-P", "plugin:io.ktor.ktor-compiler-plugin:openApiOnlyCommented=false"
		)
	}
}
