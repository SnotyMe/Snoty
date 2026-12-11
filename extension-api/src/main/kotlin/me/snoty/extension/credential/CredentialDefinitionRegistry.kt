package me.snoty.extension.credential

interface CredentialDefinitionRegistry {
	fun lookupByClass(credentialClass: Class<out Credential>): CredentialDefinition
}
