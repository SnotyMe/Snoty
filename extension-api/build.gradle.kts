plugins {
	alias(libs.plugins.kotlin.serialization)
}

dependencies { with(libs) {
	api(libraries.kotlinx.serialization)
	api(libraries.kotlinx.datetime)

	api(configuration.hoplite.core)

	api(libraries.bson.kotlin)
	api(libraries.bson.kotlinx)

	api(log.kotlinLogging)

	api(ktorLibs.openapiSchema)

	api(ktorLibs.client.core)
	api(ktorLibs.client.okhttp)
	api(ktorLibs.client.contentNegotiation)

	api(ktorLibs.server.core)
	api(ktorLibs.server.auth)

	api(libraries.openfeature)
} }
