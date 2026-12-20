package me.snoty.node.apprise

import kotlinx.serialization.Serializable
import me.snoty.extension.schema.FieldDescription

@Serializable
data class AppriseInput(
	@FieldDescription("Additional URLs to send the notification to")
	val urls: List<String>? = null,
	@FieldDescription("(stateful only) limit to stored URLs that carry this tag")
	val tag: String? = null,
	val title: String? = null,
	val body: String,
	@FieldDescription("Type of notification, sometimes shown as an icon or color")
	val type: AppriseType? = null,
	@FieldDescription("The Markup language the Body is in")
	val format: AppriseFormat? = null,
) {
	fun toAppriseRequest(credential: AppriseCredential) = AppriseRequest(
		urls = urls.orEmpty() + credential.urls,
		tag = tag,
		body = body,
		title = title,
		type = type,
		format = format,
	)
}
