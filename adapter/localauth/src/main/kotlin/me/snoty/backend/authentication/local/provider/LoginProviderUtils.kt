package me.snoty.backend.authentication.local.provider

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.http.*
import kotlinx.serialization.json.*

internal suspend fun HttpClient.fetchJsonObject(url: String, accessToken: String): JsonObject {
	val response = get(url) {
		bearerAuth(accessToken)
		accept(ContentType.Application.Json)
	}
	if (!response.status.isSuccess()) {
		throw LoginProviderException("Request to $url failed (${response.status})")
	}

	return response.body()
}

/** Looks up a dot-path such as `profile.email` in a [JsonObject] */
internal fun JsonObject.at(path: String): JsonElement? =
	path.split('.').fold(this as JsonElement?) { element, key ->
		(element as? JsonObject)?.get(key)
	}?.takeUnless { it is JsonNull }

internal fun JsonObject.stringAt(path: String): String? =
	(at(path) as? JsonPrimitive)?.contentOrNull?.takeUnless { it.isBlank() }

internal fun JsonObject.booleanAt(path: String): Boolean? =
	(at(path) as? JsonPrimitive)?.let { it.booleanOrNull ?: it.contentOrNull?.toBooleanStrictOrNull() }

internal fun JsonObject.toIdentity(provider: String, claims: ProviderClaimMappings): ExternalIdentity {
	val subject = stringAt(claims.subject)
		?: throw LoginProviderException("Provider $provider returned no subject at '${claims.subject}'")

	return ExternalIdentity(
		provider = provider,
		subject = subject,
		email = stringAt(claims.email),
		emailVerified = claims.emailVerified?.let(::booleanAt) ?: false,
		displayName = claims.name.firstNotNullOfOrNull(::stringAt),
	)
}
