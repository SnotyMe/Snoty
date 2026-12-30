package me.snoty.backend.server.plugins

import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.plugins.doublereceive.DoubleReceive
import io.ktor.server.plugins.statuspages.StatusPages
import me.snoty.backend.utils.ifDev
import me.snoty.backend.utils.otherwise
import me.snoty.extension.config.Config
import me.snoty.extension.error.BadRequestException
import me.snoty.extension.error.HttpStatusException
import me.snoty.extension.error.InternalServerErrorException
import me.snoty.extension.error.NotFoundException
import me.snoty.utils.http.respondStatus
import io.ktor.server.plugins.BadRequestException as KtorBadRequestException

fun Application.configureRouting(config: Config) {
	val logger = KotlinLogging.logger {}
	install(StatusPages) {
		// catch manually created exceptions
		// the casts to HttpStatusException are necessary because of a bug in kotlinx.serialization
		// that causes "no serializer found" exceptions when trying to serialize the concrete instance
		exception<HttpStatusException> { call, cause ->
			logger.info { "Returning HTTP ${cause.code} with message ${cause.message}" }
			@Suppress("USELESS_CAST")
			call.respondStatus(cause as HttpStatusException)
		}
		exception<KtorBadRequestException> { call, cause ->
			call.respondStatus(BadRequestException(cause.message ?: HttpStatusCode.BadRequest.description))
		}
		// catch-all for exceptions
		exception<Throwable> { call, cause ->
			val message = (
				config
					ifDev { cause.message ?: cause.javaClass.simpleName }
					otherwise { HttpStatusCode.InternalServerError.description }
				)
			logger.warn(cause) { "Encountered uncaught exception" }
			call.respondStatus(InternalServerErrorException(message))
		}
		// catch-all for unhandled calls
		unhandled { call ->
			call.respondStatus(NotFoundException())
		}
	}

	install(DoubleReceive)

	install(SelfCallRejectionPlugin)
}
