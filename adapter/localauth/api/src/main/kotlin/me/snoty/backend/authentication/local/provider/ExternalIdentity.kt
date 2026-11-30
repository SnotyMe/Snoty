package me.snoty.backend.authentication.local.provider

data class ExternalIdentity(
	val provider: String,
	val subject: String,
	val email: String?,
	val emailVerified: Boolean,
	val displayName: String?,
)
