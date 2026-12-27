import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.powerassert.gradle.PowerAssertCompilationFilter

plugins {
    alias(libs.plugins.kotlin.powerAssert)
    id("snoty.publish-publication-conventions")
    id("snoty.publish-repo-conventions")
    id("snoty.binary-compatibility-conventions")
    `java-test-fixtures`
}

group = "me.snoty.backend"

dependencies { with(libs) {
    api(projects.extensionApi)
    api(projects.nodeApi)

    api(libraries.jobrunr) {
        exclude(group = "io.insert-koin", module = "koin-core")
    }
    api(libraries.jobrunr.kotlin) {
        exclude(group = "io.insert-koin", module = "koin-core")
    }

    api(log.logback)

    api(ktorLibs.server.auth.jwt)
    api(ktorLibs.server.routingOpenapi)

    api(libraries.caffeine)
    api(libraries.jakarta.mail)

    // DO NOT use in anything but bson-related code
    implementation(database.mongodb)

    api(monitoring.opentelemetry.sdk)
    api(monitoring.micrometer)
    implementation(monitoring.opentelemetry.instrumentation.incubator)

    testFixturesImplementation(tests.json)
    testFixturesApi(tests.junit)
    testFixturesRuntimeOnly(tests.junit.launcher)
    testFixturesApi(kotlin("test"))
    testFixturesApi(koin.test)
    testFixturesApi(tests.mockk)
    testFixturesApi(tests.testcontainers.junit)
}}

tasks.test {
    useJUnitPlatform()
}

@OptIn(ExperimentalKotlinGradlePluginApi::class)
powerAssert {
    functions = listOf("kotlin.assert", "kotlin.test.assertEquals", "kotlin.test.assertNull")
    compilationFilter = PowerAssertCompilationFilter {
        it.name in listOf("test", "testFixtures")
    }
}
