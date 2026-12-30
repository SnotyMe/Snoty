package me.snoty.backend.authentication.local

import io.github.oshai.kotlinlogging.KotlinLogging
import me.snoty.backend.authentication.local.dto.LocalAuthLoginResponse
import me.snoty.backend.authentication.local.provider.LoginProviderRegistry
import me.snoty.extension.error.BadRequestException
import me.snoty.extension.error.ConflictException
import me.snoty.extension.error.NotFoundException
import me.snoty.extension.error.NotImplementedException
import me.snoty.extension.error.UnauthorizedException
import org.koin.core.annotation.Single
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder
import org.springframework.security.crypto.keygen.KeyGenerators
import java.util.*

@Single
class LocalAuthService(
	private val persistenceService: LocalAuthPersistenceService,
	private val jwtService: JwtService,
	private val providerRegistry: LoginProviderRegistry,
	private val config: LocalAuthConfig,
) {
	private val logger = KotlinLogging.logger {}

	private val encoder = Argon2PasswordEncoder(
		/* saltLength = */ 16,
		/* hashLength = */ 32,
		/* parallelism = */ 1,
		/* memory = */ 32 * 1024,
		/* iterations = */ 1,
	)
	private val dummyPasswordGenerator = KeyGenerators.secureRandom(16)
	private val emailRegex = config.basic.selfRegistration.emailRegex.toRegex()

	suspend fun createUser(email: String, password: String, displayName: String): LocalAuthLoginResponse {
		val email = normalizeEmail(email)
		if (!email.matches(emailRegex)) {
			throw BadRequestException("Invalid email address!")
		}

		if (persistenceService.getUserByEmail(email) != null) {
			throw ConflictException("User with this email already exists")
		}

		val passwordHash = encoder.encode(password)!!

		val user = persistenceService.createUser(
			email = email,
			passwordHash = passwordHash,
			displayName = displayName,
		)

		return createLoginResponse(user)
	}

	suspend fun loginUser(email: String, password: String): LocalAuthLoginResponse {
		val lookup = persistenceService.getUserWithPasswordHash(normalizeEmail(email))
		// provider-only accounts have no password hash and can't log in with a password
		val passwordHash = lookup?.second

		// matching is always executed to prevent timing attacks
		val passwordMatches = encoder.matches(
			password,
			passwordHash ?: encoder.encode(dummyPasswordGenerator.generateKey().contentToString()),
		)

		if (!passwordMatches || lookup == null || passwordHash == null) {
			throw BadRequestException("Invalid email or password")
		}

		return createLoginResponse(lookup.first)
	}

	@Suppress("detekt:ThrowsCount")
	suspend fun loginWithProvider(providerId: String, code: String, redirectUrl: String): LocalAuthLoginResponse {
		val provider = providerRegistry.get(providerId)
			?: throw NotFoundException("Unknown login provider '$providerId'")
		val providerConfig = config.providers.getValue(providerId)

		val identity = try {
			provider.exchange(code, redirectUrl)
		} catch (e: Exception) {
			logger.warn(e) { "Login with provider $providerId failed" }
			throw UnauthorizedException("Login with $providerId failed")
		}

		persistenceService.getUserByIdentity(identity.provider, identity.subject)?.let {
			return createLoginResponse(it)
		}

		val identityEmail = identity.email?.let(::normalizeEmail)
		val existingUser = identityEmail?.let { persistenceService.getUserByEmail(it) }
		if (existingUser != null) {
			val linkMode = providerConfig.linkMode ?: config.linkMode
			if (!linkMode.mayLink(identity.emailVerified)) {
				throw ConflictException("An account with this email already exists, but linking is disabled")
			}

			persistenceService.addIdentity(existingUser.id, identity)
			return createLoginResponse(existingUser)
		}

		if (!providerConfig.selfRegistration) {
			throw NotImplementedException("Self registration is disabled for this provider")
		}

		val email = identityEmail
			?: throw BadRequestException("The provider ${identity.provider} didn't return an email address")
		val newUser = persistenceService.createUserWithIdentity(
			email = email,
			displayName = identity.displayName ?: email,
			identity = identity,
		)
		return createLoginResponse(newUser)
	}

	suspend fun refreshToken(refreshToken: String): LocalAuthLoginResponse {
		val userId = jwtService.getUserIdFromRefreshToken(refreshToken)
		val user = persistenceService.getUserById(userId)
			?: throw BadRequestException("Invalid refresh token")

		return createLoginResponse(user)
	}

	private fun normalizeEmail(email: String) =
		email.trim().lowercase(Locale.ROOT)

	private fun createLoginResponse(user: LocalUser) = LocalAuthLoginResponse(
		accessToken = jwtService.createAccessToken(user),
		refreshToken = jwtService.createRefreshToken(user),
	)
}
