package me.snoty.backend.authentication.local

import me.snoty.backend.database.sql.utils.utcTimestamp
import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.Table
import org.koin.core.annotation.Single

/**
 * External login identities linked to a [AccountTable] account
 */
@Single(binds = [Table::class])
class IdentityTable(accountTable: AccountTable) : Table("localauth_identity") {
	val provider = text("provider")
	val subject = text("subject")
	val userId = reference("user_id", accountTable, onDelete = ReferenceOption.CASCADE)
	val email = text("email").nullable()
	val createdAt = utcTimestamp("created_at", defaultNow = true)

	override val primaryKey = PrimaryKey(provider, subject)
}
