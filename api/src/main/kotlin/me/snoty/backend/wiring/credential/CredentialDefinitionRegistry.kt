package me.snoty.backend.wiring.credential

import me.snoty.extension.credential.Credential
import me.snoty.extension.credential.CredentialDefinition

interface CredentialDefinitionRegistry {
	fun lookupByType(credentialType: String): CredentialDefinition
	fun lookupByClass(credentialClass: Class<out Credential>): CredentialDefinition
	fun getAll(): Collection<CredentialDefinition>
}
