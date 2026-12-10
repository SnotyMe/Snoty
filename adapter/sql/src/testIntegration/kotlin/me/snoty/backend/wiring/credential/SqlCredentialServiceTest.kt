package me.snoty.backend.wiring.credential

import me.snoty.backend.database.sql.testDatabaseProvider
import me.snoty.backend.utils.snotyJson
import kotlin.uuid.Uuid

class SqlCredentialServiceTest : CredentialServiceSpec({ Uuid.random().toString() }) {
	private val db = testDatabaseProvider.getDatabase {}

	private val credentialTable = CredentialTable()

	override val service: CredentialService = SqlCredentialService(
		db = db,
		json = snotyJson {},
		registry = credentialRegistry,
		credentialTable = credentialTable,
		authenticationProvider = authenticationProvider,
	)
}
