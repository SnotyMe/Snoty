package me.snoty.node.moodle

import kotlinx.serialization.Serializable
import me.snoty.extension.errors.NodeFailureException

@Serializable
data class MoodleRpcException(
	val errorcode: String,
	val message: String,
)

fun MoodleRpcException.map() = when (errorcode) {
	"invalidtoken" -> MoodleInvalidTokenException()
	else -> MoodleUnknownException(errorcode, message)
}

abstract class MoodleException(type: String? = null, title: String? = null, description: String) : NodeFailureException(
	type = type ?: "moodle.genericfailure",
	title = title ?: "Moodle API error",
	description = description,
)
class MoodleInvalidTokenException : MoodleException(
	type = "moodle.authfailure",
	title = "Moodle Authentication Error",
	description = "Failed to authenticate with Moodle. Please check your credentials. They may have expired.",
)
class MoodleUnknownException(
	errorCode: String,
	message: String,
) : MoodleException(description = "$errorCode - $message")
