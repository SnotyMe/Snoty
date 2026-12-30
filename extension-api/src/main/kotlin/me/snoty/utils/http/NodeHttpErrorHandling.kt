package me.snoty.utils.http

import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.expectSuccess
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.util.AttributeKey
import me.snoty.extension.error.NodeFailureException
import me.snoty.extension.notification.NotificationAttribute
import me.snoty.extension.notification.NotificationAttributes
import me.snoty.utils.orNull
import java.net.ConnectException
import java.net.UnknownHostException

class NodeHttpErrorHandlingConfig {
	lateinit var failureDomain: String
	lateinit var displayName: String

	/**
	 * Whether to pass the error response content onto the User
	 * Set to `false` for Nodes that should keep the response content private (i.e. server-wide authentication)
	 */
	var exposeResponseContent: Boolean = true
}

private val PermittedStatusCodesKey = AttributeKey<List<HttpStatusCode>>("PermittedStatusCodes")
var HttpRequestBuilder.permittedStatusCodes
	get() = attributes.getOrNull(PermittedStatusCodesKey)
	set(value) =
		value?.let { attributes.put(PermittedStatusCodesKey, value) }
			?: attributes.remove(PermittedStatusCodesKey)

val NodeHttpErrorHandling = createClientPlugin("NodeHttpErrorHandling", ::NodeHttpErrorHandlingConfig) {
	val displayName = "${pluginConfig.displayName} Request"
	val failureDomain = pluginConfig.failureDomain

	on(Send) { request ->
		val expectSuccess = request.expectSuccess
		// disable Ktor's built-in validator before proceeding
		request.expectSuccess = false

		try {
			val call = proceed(request)
			val response = call.response

			if (
				!expectSuccess
				|| response.status.isSuccess()
				|| response.status.isRedirect()
				|| request.permittedStatusCodes?.contains(response.status) == true
			) return@on call

			val bodyText = response.bodyAsText()
			val status = response.status.copy(
				// if the remote server does not send the status description explicitly, fall back to the default description
				description = response.status.description.orNull() ?: HttpStatusCode.fromValue(response.status.value).description,
			)
			throw NodeFailureException(
				type = "$failureDomain.status",
				title = "$displayName failed",
				description = "A request returned an unexpected status code: $status",
				attributes = when {
					pluginConfig.exposeResponseContent -> NotificationAttributes(
						NotificationAttribute.DEBUG_DETAILS_CONTENT to bodyText,
						NotificationAttribute.DEBUG_DETAILS_LANGUAGE to CONTENT_TYPE_MARKDOWN_MAP[response.contentType()?.withoutParameters()],
					)

					else -> null
				},
			)
		} catch (e: NodeFailureException) {
			throw e
		} catch (e: Exception) {
			val unwrappedTimeoutException = e.cause?.takeIf(::isTimeoutException)
				// what the fuck is Ktor doing bro
				?: e.cause?.cause?.takeIf(::isTimeoutException)
			@Suppress("USELESS_IS_CHECK") // necessary to have if-only branch
			when (e) {
				is UnknownHostException -> throw NodeFailureException(
					type = "$failureDomain.unknownHost",
					title = "$displayName failed to connect",
					description = e.message ?: "Unknown host",
					cause = e,
				)

				is Exception if (isTimeoutException(e) || unwrappedTimeoutException != null) -> throw NodeFailureException(
					type = "$failureDomain.timeout",
					title = "$displayName timed out",
					description = unwrappedTimeoutException?.message ?: e.message,
					cause = e,
				)

				is ConnectException -> throw NodeFailureException(
					type = "$failureDomain.connection",
					title = "$displayName failed to connect",
					description = e.message ?: "Connection error",
					cause = e,
				)

				else -> throw NodeFailureException(
					type = "$failureDomain.unknown",
					title = "$displayName failed",
					description = "Unknown error",
					graceful = false,
					cause = e,
				)
			}
		}
	}
}

private val CONTENT_TYPE_MARKDOWN_MAP = mapOf(
	ContentType.Application.Json to "json",
	ContentType.Application.ProblemJson to "json",

	ContentType.Text.Xml to "xml",
	ContentType.Application.Xml to "xml",
	ContentType.Application.ProblemXml to "xml",
)
private fun isTimeoutException(e: Throwable): Boolean =
	e is HttpRequestTimeoutException ||
		e is ConnectTimeoutException ||
		e is SocketTimeoutException
