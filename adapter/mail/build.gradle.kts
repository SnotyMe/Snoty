plugins {
	id("snoty.extension-conventions")
}

dependencies {
	compileOnly(projects.backendApi)

	runtimeOnly(libs.libraries.angus)
}
