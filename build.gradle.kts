@file:Suppress("UnstableApiUsage", "AvoidApplyPluginMethod")


apply(from = "version.gradle.kts")

plugins {
    application
    alias(ktorLibs.plugins.ktor)
    id("me.snoty.api-plugin")
    id("snoty.buildinfo-conventions")
    id("snoty.doctor-conventions")
    id("snoty.kotlin-conventions")
    id("snoty.idea-conventions")
    id("snoty.testintegration-conventions")
    id("snoty.publish-repo-conventions")
    id("snoty.frontend-conventions")
}
// plugins applied after version.gradle.kts
apply(plugin = "snoty.catalog-conventions")
apply(plugin = "snoty.jib-conventions")

val isDevelopment: Boolean = project.findProperty("me.snoty.development")?.toString().toBoolean()

val nonJvmProjects = setOf(":backend-bom")
subprojects {
    apply(from = "$rootDir/version.gradle.kts")
    if (path in nonJvmProjects) return@subprojects
    apply(plugin = "snoty.kotlin-conventions")
    apply(plugin = "me.snoty.api-plugin")
}

val devSourceSet = sourceSets.create("dev") {
    val main = sourceSets.main.get()
    compileClasspath += main.output
    runtimeClasspath += main.output
}

testing.suites.withType<JvmTestSuite>().configureEach {
    dependencies { with(libs) {
        implementation(ktorLibs.server.testHost)
        implementation(tests.json)
        implementation(monitoring.opentelemetry.testing)
        implementation(devSourceSet.output)
    }}
}

val devImplementation: Configuration = configurations.getByName("devImplementation") {
    extendsFrom(configurations.implementation.get())
}

dependencies { with(libs) {
    implementation(projects.backendApi)
	implementation(projects.adapter.adapterApi)

    implementation(projects.adapter.memory)

	// feature flag
	implementation(projects.adapter.flagd)

	// database
    implementation(projects.adapter.mongodb)
    implementation(projects.adapter.sql)

	// authentication
    implementation(projects.adapter.localauth)
	implementation(projects.adapter.oidc)
	implementation(projects.adapter.keycloak)

    // other adapters
    implementation(projects.adapter.redis)
    implementation(projects.adapter.mail)

    devImplementation(libs.koin.annotations)
    implementation(koin.slf4j)
    implementation(libraries.coroutines.core)
    implementation(libraries.liqp)

    // configuration
    implementation(configuration.hoplite.yaml)

    // ktor server
    implementation(ktorLibs.serialization.kotlinx.json)

    implementation(ktorLibs.server.core)
    implementation(ktorLibs.server.netty)

    // ktor plugins
    implementation(ktorLibs.server.sse)
    implementation(ktorLibs.server.cors)
    implementation(ktorLibs.server.callLogging)
    implementation(ktorLibs.server.callId)
    implementation(ktorLibs.server.forwardedHeader)
    implementation(ktorLibs.server.defaultHeaders)
    implementation(ktorLibs.server.statusPages)
    implementation(ktorLibs.server.doubleReceive)
    implementation(ktorLibs.server.auth)
    implementation(ktorLibs.server.auth.jwt)
    implementation(ktorLibs.server.contentNegotiation)
    implementation(ktorLibs.server.swagger)
    implementation(ktorLibs.server.routingOpenapi)
    implementation(cohort.ktor)
    implementation(koin.ktor)

    // monitoring
    implementation(monitoring.ktor.opentelemetry)
    implementation(ktorLibs.server.metrics.micrometer)
    implementation(monitoring.micrometer.prometheus)
    implementation(monitoring.opentelemetry.sdk.autoconfigure)
    implementation(monitoring.opentelemetry.exporter.otlp)
    implementation(monitoring.opentelemetry.kotlin)
    implementation(monitoring.opentelemetry.logback)

    // logging
    implementation(log.logback)
    implementation(log.kotlinLogging)
    implementation(log.coroutines)

    // feature flags
    implementation(libraries.openfeature)
    implementation(libraries.openfeature.flagd)

    implementation(projects.nodes)

    // dev
    devImplementation(authentication.keycloak.adminClient)
    devImplementation(monitoring.opentelemetry.sdk)
    file("dist/extensions").listFiles()?.let {
        implementation(files(it))
    }
}}

if (isDevelopment) {
    tasks.run.configure {
        classpath += devSourceSet.output
    }
}

ktor {
    openApi {
        enabled = true
        codeInferenceEnabled = true
        onlyCommented = false
    }
}

application {
    mainClass.set("me.snoty.backend.MainKt")

    // https://github.com/open-telemetry/opentelemetry-java-instrumentation/issues/20496
    applicationDefaultJvmArgs += "-Dio.ktor.internal.disable.sfg=true"

    if (isDevelopment) {
        applicationDefaultJvmArgs += "-Dio.ktor.development=$isDevelopment"
    }
}

tasks.test {
    jvmArgs("-Dio.ktor.development=true")
}

// val shadowTasks = setOf(
//     "shadowJar", "startShadowScripts", "shadowDistTar", "shadowDistZip", "installShadowDist", "runShadow", "buildFatJar", "runFatJar",
// )
// tasks.configureEach {
//     if (name in shadowTasks) enabled = false
// }
