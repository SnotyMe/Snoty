@file:UsesBackendApi

package me.snoty.node.mail

import kotlinx.serialization.Serializable
import me.snoty.backend.UsesBackendApi
import me.snoty.backend.mail.TEXT_HTML_UTF8
import me.snoty.extension.schema.FieldDefaultValue
import me.snoty.extension.schema.FieldHidden
import me.snoty.node.NodeSettings

@Serializable
data class MailSettings(
	val to: String,
	@FieldHidden
	@FieldDefaultValue(TEXT_HTML_UTF8)
	val mimeType: String = TEXT_HTML_UTF8,
) : NodeSettings
