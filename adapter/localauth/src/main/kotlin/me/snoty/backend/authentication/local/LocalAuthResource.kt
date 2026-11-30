package me.snoty.backend.authentication.local

import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.routing.openapi.*
import me.snoty.backend.authentication.local.dto.LocalAuthLoginRequest
import me.snoty.backend.authentication.local.dto.LocalAuthProviderCallbackRequest
import me.snoty.backend.authentication.local.dto.LocalAuthRefreshRequest
import me.snoty.backend.authentication.local.dto.LocalAuthRegisterRequest
import me.snoty.backend.server.routing.Resource
import me.snoty.backend.utils.NotImplementedException
import me.snoty.backend.utils.respondStatus
import org.koin.core.Koin
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single

@Single
@Named("localAuth")
fun localAuthResource(koin: Koin) = Resource {
	val localAuthConfig: LocalAuthConfig by koin.inject()
	val service: LocalAuthService by koin.inject()

	route("/auth/local") {
		post("/register") {
			if (!localAuthConfig.basic.enabled)
				return@post call.respondStatus(NotImplementedException("Basic authentication is disabled"))
			if (!localAuthConfig.basic.selfRegistration.enabled)
				return@post call.respondStatus(NotImplementedException("Self-registration is disabled"))

			val request: LocalAuthRegisterRequest = call.receive()

			val response = service.createUser(
				email = request.email,
				password = request.password,
				displayName = request.displayName,
			)

			return@post call.respond(response)
		}

		post("/login") {
			if (!localAuthConfig.basic.enabled)
				return@post call.respondStatus(NotImplementedException("Basic authentication is disabled"))

			val request: LocalAuthLoginRequest = call.receive()

			val response = service.loginUser(
				email = request.email,
				password = request.password,
			)

			return@post call.respond(response)
		}

		post("/refresh") {
			val request: LocalAuthRefreshRequest = call.receive()

			val response = service.refreshToken(
				refreshToken = request.refreshToken,
			)

			return@post call.respond(response)
		}

		post("/providers/{providerId}/callback") {
			val providerId = call.parameters["providerId"]!!
			val request: LocalAuthProviderCallbackRequest = call.receive()

			val response = service.loginWithProvider(
				providerId = providerId,
				code = request.code,
				redirectUrl = request.redirectUrl,
			)

			return@post call.respond(response)
		}
	}.describe {
		tag("auth")
	}
}
