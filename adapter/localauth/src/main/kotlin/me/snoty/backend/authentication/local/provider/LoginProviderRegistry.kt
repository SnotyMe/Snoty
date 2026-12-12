package me.snoty.backend.authentication.local.provider

import me.snoty.backend.authentication.local.LocalAuthConfig
import me.snoty.backend.authentication.local.LoginProviderConfig
import me.snoty.extension.config.ConfigLoader
import org.koin.core.Koin
import org.koin.core.annotation.Single

@Single
class LoginProviderRegistry(
	localAuthConfig: LocalAuthConfig,
	configLoader: ConfigLoader,
	koin: Koin,
) {
	data class RegisteredLoginProvider(
		val provider: LoginProvider,
		val config: LoginProviderConfig,
	)

	private val providers: Map<String, RegisteredLoginProvider> = run {
		val types = koin.getAll<LoginProviderType<*>>().associateBy { it.type }

		localAuthConfig.providers.mapValues { (instanceId, common) ->
			val typeId = common.type ?: instanceId
			val type = types[typeId]
				?: error("Login provider '$instanceId' has unknown type '$typeId', available: ${types.keys}")

			RegisteredLoginProvider(
				provider = type.create(instanceId, configLoader),
				config = common,
			)
		}
	}

	fun get(providerId: String): LoginProvider? = providers[providerId]?.provider
	fun getProviders(): Collection<RegisteredLoginProvider> = providers.values
}
