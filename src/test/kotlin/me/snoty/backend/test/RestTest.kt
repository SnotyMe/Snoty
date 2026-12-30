package me.snoty.backend.test

import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.routing.Route
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import me.snoty.backend.server.plugins.configureRouting
import me.snoty.backend.server.plugins.configureSerialization
import me.snoty.backend.utils.BaseSnotyJson
import me.snoty.extension.config.Config

fun ktorApplicationTest(
	config: Config = TestConfig,
	configure: Application.() -> Unit = {},
	routes: Route.() -> Unit = {},
	block: suspend ApplicationTestBuilder.() -> Unit,
) {
	testApplication {
		application {
			configureSerialization(BaseSnotyJson)
			configureRouting(config)
			configure()
		}

		routing {
			routes()
		}

		client = createClient {
			install(ContentNegotiation) {
				json()
			}
		}

		block()
	}
}
