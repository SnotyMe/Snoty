package me.snoty.backend.authentication.local.provider

data class ProviderClaimMappings(
	val subject: String,
	val email: String,
	val emailVerified: String?,
	val name: List<String>,
)
