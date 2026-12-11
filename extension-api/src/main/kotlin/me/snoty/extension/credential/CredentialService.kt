package me.snoty.extension.credential

import me.snoty.core.user.UserId
import kotlin.reflect.KClass

interface CredentialService {
    suspend fun resolve(userId: UserId, credentialId: String): ResolvedCredential<out Credential>?
    suspend fun <T : Credential> resolve(userId: UserId, credentialId: String, type: KClass<T>): ResolvedCredential<T>?
}
