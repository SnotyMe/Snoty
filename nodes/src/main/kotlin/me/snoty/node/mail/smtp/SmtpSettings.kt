@file:UsesBackendApi

package me.snoty.node.mail.smtp

import kotlinx.serialization.Serializable
import me.snoty.backend.UsesBackendApi
import me.snoty.backend.mail.TEXT_HTML_UTF8
import me.snoty.backend.mail.impl.smtp.SmtpConfig
import me.snoty.extension.schema.FieldCensored
import me.snoty.extension.schema.FieldDefaultValue
import me.snoty.extension.schema.FieldHidden
import me.snoty.extension.schema.FieldName
import me.snoty.extension.schema.NumberRange
import me.snoty.node.NodeSettings

@Serializable
data class SmtpSettings(
	val host: String,
	@FieldDefaultValue("587")
	@NumberRange(min = 1.0, max = 65535.0) // can't use `UShort.MAX_VALUE.toDouble` because KSP doesn't evaluate it :(
	val port: Int,
	@FieldName("STARTTLS")
	val startTls: Boolean = false,
	val username: String,
	@FieldCensored
	val password: String,
	val from: String,
	val to: String,
	@FieldHidden
	@FieldDefaultValue(TEXT_HTML_UTF8)
	val mimeType: String = TEXT_HTML_UTF8,
) : NodeSettings

fun SmtpSettings.toConfiguration() = SmtpConfig(
	host = host,
	port = port,
	startTls = startTls,
	username = username,
	password = password,
	from = from,
)
