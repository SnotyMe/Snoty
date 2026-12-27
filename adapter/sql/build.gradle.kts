plugins {
	id("snoty.extension-conventions")
	id("snoty.testintegration-conventions")
}

dependencies { with (libs) {
	compileOnly(projects.adapter.adapterApi)
	compileOnly(projects.adapter.localauth.localauthApi)

	implementation(database.exposed.core)
	implementation(database.exposed.jdbc)
	implementation(database.exposed.json)
	implementation(database.exposed.datetime)
	implementation(database.exposed.migration.core)
	implementation(database.exposed.migration.jdbc)

	implementation(database.flyway.core)
	implementation(database.flyway.postgres)

	implementation(database.hikari)
	implementation(database.postgres)
	implementation(database.sqlite)
	implementation(database.jdbc.opentelemetry)
	implementation(database.p6spy)

	implementation(cohort.api)
	implementation(cohort.hikari)

	implementation(configuration.hoplite.hikari) {
		exclude(group = "com.zaxxer", module = "HikariCP")
	}

	testImplementation(tests.testcontainers.postgres)
	testImplementation(projects.adapter.localauth.localauthApi)
	testImplementation(testFixtures(projects.backendApi))
}}

tasks.named<Test>("testIntegration") {
	enabled = false
}

fun registerDatabaseTest(dbName: String, dbCode: String) {
	val testIntegration = tasks.register("testIntegration${dbName}", Test::class) {
		description = "Runs the integration tests for the $dbName database"
		group = LifecycleBasePlugin.VERIFICATION_GROUP
		testClassesDirs = sourceSets.testIntegration.get().output.classesDirs
		classpath = sourceSets.testIntegration.get().runtimeClasspath
		useJUnitPlatform()
		systemProperty("snoty.test.database", dbCode)
		systemProperty("junit.jupiter.displayname.generator.default", "me.snoty.backend.test.DatabaseDisplayNameGenerator")
	}

	tasks.check {
		dependsOn(testIntegration)
	}
}

registerDatabaseTest("Postgres", "postgres")
registerDatabaseTest("SQLite", "sqlite")
