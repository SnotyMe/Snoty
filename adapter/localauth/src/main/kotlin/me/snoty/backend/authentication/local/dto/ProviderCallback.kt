@file:Suppress("detekt:Filename")

package me.snoty.backend.authentication.local.dto

import kotlinx.serialization.Serializable

@Serializable
data class LocalAuthProviderCallbackRequest(
	val code: String,
	/** Must be the same redirect URI that was used to authorize. */
	val redirectUrl: String,
)
