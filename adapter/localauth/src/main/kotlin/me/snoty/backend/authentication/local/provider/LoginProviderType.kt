package me.snoty.backend.authentication.local.provider

import me.snoty.backend.authentication.AuthenticationAdapter
import me.snoty.backend.authentication.local.LocalAuthConfig
import me.snoty.extension.config.ConfigLoader
import me.snoty.extension.config.load

/**
 * Describes a kind of login provider (e.g. `github`) and builds configured instances of it
 */
abstract class LoginProviderType<C : Any>(
	val type: String,
	private val loadConfig: (configLoader: ConfigLoader, prefix: String) -> C,
) {
	protected abstract fun create(instanceId: String, config: C): LoginProvider

	fun create(instanceId: String, configLoader: ConfigLoader): LoginProvider =
		create(
			instanceId,
			loadConfig(
				configLoader,
				"${AuthenticationAdapter.CONFIG_GROUP}.${LocalAuthConfig::providers.name}.$instanceId",
			),
		)
}

inline fun <reified C : Any> loginProviderConfig(): (ConfigLoader, String) -> C =
	{ configLoader, prefix -> configLoader.load<C>(prefix) }
