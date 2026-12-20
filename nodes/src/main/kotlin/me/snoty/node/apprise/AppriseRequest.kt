package me.snoty.node.apprise

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class AppriseType {
	@SerialName("info")
	INFO,

	@SerialName("success")
	SUCCESS,

	@SerialName("warning")
	WARNING,

	@SerialName("failure")
	FAILURE,
}

@Serializable
enum class AppriseFormat {
	@SerialName("text")
	TEXT,

	@SerialName("markdown")
	MARKDOWN,

	@SerialName("html")
	HTML,
}

/**
 * Because Python cannot deal with null values, we have to omit unset keys.
 */
@Serializable
data class AppriseRequest(
	@EncodeDefault(EncodeDefault.Mode.NEVER)
	val urls: List<String>? = null,
	@EncodeDefault(EncodeDefault.Mode.NEVER)
	val tag: String? = null,
	@EncodeDefault(EncodeDefault.Mode.NEVER)
	val title: String? = null,
	val body: String,
	@EncodeDefault(EncodeDefault.Mode.NEVER)
	val type: AppriseType? = null,
	@EncodeDefault(EncodeDefault.Mode.NEVER)
	val format: AppriseFormat? = null,
)
