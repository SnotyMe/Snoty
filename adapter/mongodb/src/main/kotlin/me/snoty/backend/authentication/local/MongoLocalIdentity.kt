package me.snoty.backend.authentication.local

import me.snoty.core.user.UserId
import org.bson.types.ObjectId
import kotlin.time.Clock
import kotlin.time.Instant

data class MongoLocalIdentity(
	val _id: ObjectId = ObjectId(),
	val provider: String,
	val subject: String,
	val userId: UserId,
	val email: String?,
	val createdAt: Instant = Clock.System.now(),
)
