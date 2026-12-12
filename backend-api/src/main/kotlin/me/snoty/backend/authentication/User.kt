package me.snoty.backend.authentication

import kotlinx.serialization.Serializable
import me.snoty.core.user.UserId

@Serializable
data class User(
	val id: UserId,
	val name: String,
	val email: String,
)

@Serializable
data class UserDetails(
	val id: UserId,
	val email: String,
	val displayName: String?,
)
