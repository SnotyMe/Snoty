package me.snoty.backend.authentication.local

import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.jwt.jwt
import me.snoty.backend.authentication.AuthenticationProvider
import me.snoty.backend.authentication.Role
import me.snoty.backend.authentication.User
import me.snoty.backend.authentication.UserDetails
import me.snoty.backend.utils.parseAuthHeader
import me.snoty.core.user.UserId
import me.snoty.extension.error.UnauthorizedException
import me.snoty.utils.http.respondStatus
import org.koin.core.annotation.Single

@Single
class LocalAuthenticationProvider(
	private val localAuthPersistenceService: LocalAuthPersistenceService,
	private val jwtService: JwtService,
) : AuthenticationProvider {
	override suspend fun getUserById(userId: UserId): User? =
		localAuthPersistenceService.getUserById(userId)?.toUser()

	override suspend fun getRolesByToken(token: String): List<Role> {
		val jwt = jwtService.verify(token, JwtService.CLAIM_TYPE_ACCESS)

		return getRolesById(UserId(jwt.subject))
	}

	override suspend fun getRolesById(userId: UserId): List<Role> =
		localAuthPersistenceService.getRolesByUserId(userId)

	override suspend fun getUserDetails(userId: UserId, token: String): UserDetails {
		val user = localAuthPersistenceService.getUserById(userId)
			?: throw UnauthorizedException("User not found")
		return UserDetails(
			id = user.id,
			email = user.email,
			displayName = user.displayName,
		)
	}

	override fun configureKtor(application: Application): Unit = with(application) {
		install(Authentication) {
			jwt("jwt-auth") {
				authHeader { call ->
					call.request.parseAuthHeader()
				}

				val jwtVerifier = jwtService.verifierBuilder()
					.withClaim(JwtService.CLAIM_TYPE, JwtService.CLAIM_TYPE_ACCESS)
					.build()
				verifier(jwtVerifier)

				challenge { _, _ ->
					call.respondStatus(UnauthorizedException("JWT is invalid"))
				}

				validate { credential ->
					JWTPrincipal(credential.payload)
				}
			}
		}
	}
}
