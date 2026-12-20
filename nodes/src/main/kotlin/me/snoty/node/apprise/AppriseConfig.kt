package me.snoty.node.apprise

import com.sksamuel.hoplite.fp.getOrElse
import kotlinx.serialization.Serializable
import me.snoty.extension.config.ConfigLoader
import me.snoty.extension.config.loadConfig
import me.snoty.extension.credential.Credential
import me.snoty.extension.credential.CredentialRef
import me.snoty.extension.credential.RegisterCredential
import me.snoty.extension.schema.FieldCensored
import me.snoty.extension.schema.FieldDescription
import me.snoty.extension.schema.FieldHidden
import me.snoty.extension.schema.FieldName
import me.snoty.node.NodeSettings

@Serializable
@RegisterCredential("Apprise")
data class AppriseCredential(
	@FieldName("Apprise URLs")
	@FieldCensored
	@FieldDescription("Apprise URLs (tgram://…, signal://…)")
	val urls: List<String> = emptyList(),

	@FieldHidden
	@FieldName("Server URL")
	@FieldDescription("Base URL of the apprise-api instance, e.g. http://apprise:8000")
	val serverUrl: String? = null,

	@FieldHidden
	@FieldDescription("Key of the config stored on the Apprise server (stateful mode only)")
	val configKey: String? = null,

	@FieldHidden
	@FieldCensored
	@FieldDescription("Optional bearer token, if the server sits behind an authenticating proxy")
	val token: String? = null,
) : Credential()

@Serializable
data class AppriseSettings(
	val credentials: CredentialRef<AppriseCredential>? = null,
) : NodeSettings

data class GlobalAppriseConfig(
	val serverUrl: String,
	val token: String? = null,
)

fun loadAppriseConfig(configLoader: ConfigLoader) =
	configLoader.loadConfig<GlobalAppriseConfig>("apprise").getOrElse { null }
