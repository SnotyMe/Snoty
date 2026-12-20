package me.snoty.node.apprise

import kotlinx.serialization.Serializable

@Serializable
data class AppriseInput(
	val urls: List<String>? = null,
	val tag: String? = null,
	val title: String? = null,
	val body: String,
	val type: AppriseType? = null,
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
