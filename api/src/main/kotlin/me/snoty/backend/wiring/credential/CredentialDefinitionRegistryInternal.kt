package me.snoty.backend.wiring.credential

import me.snoty.extension.credential.CredentialDefinition
import me.snoty.extension.credential.CredentialDefinitionRegistry

interface CredentialDefinitionRegistryInternal : CredentialDefinitionRegistry {
	fun lookupByType(credentialType: String): CredentialDefinition
	fun getAll(): Collection<CredentialDefinition>
}
