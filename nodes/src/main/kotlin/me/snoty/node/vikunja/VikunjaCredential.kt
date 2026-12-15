package me.snoty.node.vikunja

import kotlinx.serialization.Serializable
import me.snoty.extension.credential.Credential
import me.snoty.extension.credential.RegisterCredential
import me.snoty.extension.schema.FieldCensored
import me.snoty.extension.schema.FieldDescription

@Serializable
@RegisterCredential("Vikunja")
data class VikunjaCredential(
	@FieldDescription("The URL you use to log in")
	val baseUrl: String,
	@FieldCensored
	@FieldDescription("The Vikunja API token. Create through User Settings -> API Tokens")
	val apiToken: String,
) : Credential() {
	val normalizedBaseUrl
		get() = baseUrl.removeSuffix("/").removeSuffix("/api/v2")
}
