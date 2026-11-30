package me.snoty.backend.authentication.local

import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.datetime.timestamp
import org.koin.core.annotation.Single

/**
 * External login identities linked to a [AccountTable] account
 */
@Single
class IdentityTable(accountTable: AccountTable) : Table("localauth_identity") {
	val provider = text("provider")
	val subject = text("subject")
	val userId = reference("user_id", accountTable, onDelete = ReferenceOption.CASCADE)
	val email = text("email").nullable()
	val createdAt = timestamp("created_at")

	override val primaryKey = PrimaryKey(provider, subject)
}
