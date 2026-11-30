package me.snoty.backend.authentication.local

import kotlinx.serialization.Serializable
import me.snoty.backend.authentication.AuthenticationMetadata

@Serializable
data class LocalAuthenticationMetadata(
	val basic: LocalBasicMetadata,
	val providers: List<LocalLoginProviderMetadata>,
) : AuthenticationMetadata {
	override val adapter: String = LOCALAUTH_ADAPTER_TYPE
}

@Serializable
data class LocalBasicMetadata(
	val enabled: Boolean,
	/** `null` when basic auth or self-registration is disabled */
	val selfRegistration: LocalSelfRegistrationMetadata?,
)

@Serializable
data class LocalSelfRegistrationMetadata(
	val enabled: Boolean,
	val emailRegex: String,
)

@Serializable
data class LocalLoginProviderMetadata(
	val id: String,
	val displayName: String,
	val icon: String?,
	/** Authorize URL without `redirect_uri` (appended by frontend) */
	val authorizationUrl: String,
)
