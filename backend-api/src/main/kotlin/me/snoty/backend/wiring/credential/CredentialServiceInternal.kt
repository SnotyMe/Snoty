package me.snoty.backend.wiring.credential

import kotlinx.coroutines.flow.Flow
import me.snoty.backend.authentication.Role
import me.snoty.backend.wiring.credential.dto.CredentialDefinitionWithStatisticsDto
import me.snoty.backend.wiring.credential.dto.CredentialDto
import me.snoty.backend.wiring.credential.dto.CredentialScope
import me.snoty.backend.wiring.credential.dto.EnumeratedCredentialDto
import me.snoty.backend.wiring.credential.dto.PotentiallyAccessibleCredentialDto
import me.snoty.core.user.UserId
import me.snoty.extension.credential.Credential
import me.snoty.extension.credential.CredentialService
import me.snoty.extension.credential.ResolvedCredential

interface CredentialServiceInternal : CredentialService {
	suspend fun create(
		userId: UserId,
		scope: CredentialScope,
		role: Role?,
		name: String,
		credentialType: String,
		data: Credential,
	): CredentialDto

	suspend fun listDefinitionsWithStatistics(userId: UserId): List<CredentialDefinitionWithStatisticsDto>

	suspend fun enumerateCredentials(userId: UserId, credentialType: String): Flow<EnumeratedCredentialDto>
	suspend fun listCredentials(userId: UserId, credentialType: String?): Flow<PotentiallyAccessibleCredentialDto>

	suspend fun get(userId: UserId, credentialId: String): PotentiallyAccessibleCredentialDto?

	/**
	 * Modifies the credential with new data WITHOUT checking ownership or access rights.
	 */
	suspend fun <T : Credential> update(
		userId: UserId,
		credential: ResolvedCredential<T>,
		name: String,
		data: Credential,
	): CredentialDto

	suspend fun delete(credential: ResolvedCredential<*>): Boolean
}
