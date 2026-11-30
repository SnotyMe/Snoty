package me.snoty.backend.authentication.local

import me.snoty.backend.authentication.Role
import me.snoty.backend.authentication.local.provider.ExternalIdentity
import me.snoty.core.user.UserId

interface LocalAuthPersistenceService {
	/**
	 * @param passwordHash `null` for accounts that can only log in through an external provider
	 */
	suspend fun createUser(email: String, passwordHash: String?, displayName: String): LocalUser

	suspend fun getUserById(userId: UserId): LocalUser?
	suspend fun getUserByEmail(email: String): LocalUser?

	/**
	 * In one operation to prevent timing attacks by short-circuiting the password lookup
	 */
	suspend fun getUserWithPasswordHash(email: String): Pair<LocalUser, String?>?

	suspend fun getRolesByUserId(userId: UserId): List<Role>

	suspend fun getUserByIdentity(provider: String, subject: String): LocalUser?
	suspend fun addIdentity(userId: UserId, identity: ExternalIdentity)

	suspend fun createUserWithIdentity(email: String, displayName: String, identity: ExternalIdentity): LocalUser {
		val user = createUser(email = email, passwordHash = null, displayName = displayName)
		addIdentity(user.id, identity)
		return user
	}
}
