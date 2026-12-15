plugins {
	id("snoty.extension-conventions")
	id("snoty.openapi-conventions")
}

dependencies {
	implementation(projects.nodeApi)
	implementation(projects.backendApi)

	// liquid for java
	implementation(libs.libraries.liqp)
	implementation("io.github.java-diff-utils:java-diff-utils:4.15")

	implementation(libs.libraries.ical4j)

	testImplementation(testFixtures(projects.backendApi))
	testImplementation(libs.tests.konsist)
}

openApi {
	client(
		name = "vikunja",
		file = projectDir.resolve("openapi/vikunja.json"),
		packageName = "io.vikunja.client",
	) {
		openapiNormalizer.set(mapOf("FILTER" to "tag:tasks|labels"))
		modelNamePrefix.set("Vikunja")
		// incorrectly resolves to java.io.File before above prefix is added
		modelNameMappings.set(mapOf("File" to "VikunjaFile"))
	}
}
