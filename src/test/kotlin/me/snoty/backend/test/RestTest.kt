package me.snoty.backend.test

import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.routing.*
import io.ktor.server.testing.*
import me.snoty.backend.server.plugins.configureRouting
import me.snoty.backend.server.plugins.configureSerialization
import me.snoty.backend.utils.BaseSnotyJson
import me.snoty.extension.config.Config

fun ktorApplicationTest(
	config: Config = TestConfig,
	configure: Application.() -> Unit = {},
	routes: Route.() -> Unit = {},
	block: suspend ApplicationTestBuilder.() -> Unit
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
