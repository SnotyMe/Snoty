package me.snoty.extension.credential

import kotlinx.serialization.Serializable

@Serializable
data class CredentialRef<T : Credential>(
	val credentialId: String,
)
