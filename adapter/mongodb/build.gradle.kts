plugins {
	id("snoty.extension-conventions")
	id("snoty.testintegration-conventions")
}

dependencies { with(libs) {
	compileOnly(projects.adapter.adapterApi)
	compileOnly(projects.adapter.localauth.localauthApi)

	implementation(monitoring.opentelemetry.semconv)
	implementation("com.github.zafarkhaja:java-semver:0.10.2")

	api(database.mongodb)
	api(database.mongodb.kotlin.extensions)
	api(database.mongodb.sync)

	implementation(cohort.api)
	implementation(cohort.mongo)

	testIntegrationImplementation(tests.testcontainers.mongodb)
}}
