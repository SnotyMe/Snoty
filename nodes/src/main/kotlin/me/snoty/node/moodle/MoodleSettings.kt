package me.snoty.node.moodle

import kotlinx.serialization.Serializable
import me.snoty.extension.credential.Credential
import me.snoty.extension.credential.CredentialRef
import me.snoty.extension.credential.RegisterCredential
import me.snoty.extension.schema.FieldCensored
import me.snoty.extension.schema.FieldDefaultValue
import me.snoty.extension.schema.FieldDescription
import me.snoty.extension.schema.FieldHidden
import me.snoty.extension.schema.FieldName
import me.snoty.node.NodeSettings

@RegisterCredential("Moodle")
@Serializable
data class MoodleCredential(
	@FieldName("Base URL")
	@FieldDescription("Full Base URL of the Moodle URL (Dashboard page)")
	val baseUrl: String,
	val username: String,
	@FieldCensored
	val appSecret: String,
) : Credential()

@Serializable
data class MoodleSettings(
	val credentials: CredentialRef<MoodleCredential>? = null,
	@FieldDefaultValue("false")
	@FieldDescription("Whether to emit 'done' assignments (may break auto deletions on assignment completion)")
	val emitDoneAssignments: Boolean = false,
	@FieldDefaultValue("true")
	@FieldDescription("Whether to emit 'closed' assignments (you cannot submit anything)")
	val emitClosedAssignments: Boolean = true,
	@FieldDefaultValue("false")
	@FieldHidden
	@FieldDescription(
		"Fixes a bug where past assignments are emitted again as if they were new. You probably don't want to enable this.",
	)
	val emitPastAssignments: Boolean = false,
) : NodeSettings
