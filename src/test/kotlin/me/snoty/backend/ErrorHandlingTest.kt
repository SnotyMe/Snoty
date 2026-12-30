package me.snoty.backend

import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import me.snoty.backend.test.TestConfig
import me.snoty.backend.test.assertErrorResponse
import me.snoty.backend.test.ktorApplicationTest
import me.snoty.extension.config.Environment
import me.snoty.extension.error.NotFoundException
import org.json.JSONObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ErrorHandlingTest {
	@Test
	fun testNotFound() = ktorApplicationTest {
		client.get("/unknownroute").apply {
			assertEquals(HttpStatusCode.NotFound, status)
			val body = JSONObject(bodyAsText())

			assertErrorResponse(body, NotFoundException())
		}
	}

	@Test
	fun testInternalServerErrorCatchAll_DevMode() =
		internalServerErrorCatchAllTest(Environment.DEVELOPMENT, "test", "test")

	@Test
	fun testInternalServerErrorCatchAll_ProdMode() =
		internalServerErrorCatchAllTest(Environment.PRODUCTION, "test", HttpStatusCode.InternalServerError.description)

	private fun internalServerErrorCatchAllTest(environment: Environment, errorMessage: String, expected: String) =
		ktorApplicationTest(config = TestConfig.copy(environment = environment)) {
			val path = "/internalerror"

			application {
				routing {
					get(path) {
						throw RuntimeException(errorMessage)
					}
				}
			}

			client.get(path).apply {
				assertEquals(HttpStatusCode.InternalServerError, status)
				val body = JSONObject(bodyAsText())

				assertEquals(500, body["code"])
				assertEquals(expected, body["message"])
			}
		}
}
