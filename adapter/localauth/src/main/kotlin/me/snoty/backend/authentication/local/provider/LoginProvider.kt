package me.snoty.backend.authentication.local.provider

interface LoginProvider {
	val id: String
	val displayName: String
	val icon: String?

	fun authorizationUrl(): String

	/**
	 * @throws LoginProviderException if the provider rejects the code or returns unusable data
	 */
	suspend fun exchange(code: String, redirectUrl: String): ExternalIdentity
}

class LoginProviderException(message: String, cause: Throwable? = null) : Exception(message, cause)
