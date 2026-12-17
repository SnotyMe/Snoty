plugins {
	alias(libs.plugins.kotlin.serialization)
	id("snoty.publish-conventions")
	id("snoty.publish-repo-conventions")
	id("snoty.binary-compatibility-conventions")
}

group = "me.snoty.extension"

dependencies { with(libs) {
	api(libraries.kotlinx.serialization)
	api(libraries.kotlinx.datetime)

	api(configuration.hoplite.core)

	api(libraries.bson)
	api(libraries.bson.kotlin)
	api(libraries.bson.kotlinx)

	api(log.kotlinLogging)

	api(ktorLibs.openapiSchema)
	api(ktorLibs.serialization.kotlinx.json)
	api(monitoring.ktor.opentelemetry)

	api(ktorLibs.client.core)
	api(ktorLibs.client.okhttp)
	api(ktorLibs.client.contentNegotiation)

	api(ktorLibs.server.core)
	api(ktorLibs.server.auth)

	api(libraries.openfeature)

	api(monitoring.opentelemetry.api)
	api(monitoring.opentelemetry.context)
	api(monitoring.opentelemetry.semconv)
	implementation(monitoring.opentelemetry.semconv.incubating)
} }
