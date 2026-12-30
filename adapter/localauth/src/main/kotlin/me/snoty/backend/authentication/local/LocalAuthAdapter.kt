package me.snoty.backend.authentication.local

import io.ktor.openapi.*
import me.snoty.backend.adapter.Adapter
import me.snoty.backend.authentication.AuthenticationAdapter
import me.snoty.backend.authentication.local.provider.LoginProviderRegistry
import me.snoty.backend.server.routing.Resource
import me.snoty.extension.config.ConfigLoader
import me.snoty.extension.config.load
import me.snoty.utils.config.addProperties
import org.koin.core.Koin
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import kotlin.time.Duration

const val LOCALAUTH_ADAPTER_TYPE = "local"

@Module
@ComponentScan
object LocalAuthKoinModule

@Single
class LocalAuthAdapter : AuthenticationAdapter {
	override val supportedTypes = listOf(LOCALAUTH_ADAPTER_TYPE)

	override val koinModule = LocalAuthKoinModule.module()

	override fun autoconfigure(event: Adapter.OnAutoconfigure) {
		event.configLoaderBuilder.addProperties(
			"${AuthenticationAdapter.CONFIG_GROUP}.adapter" to supportedTypes.first(),
		)
	}

	override suspend fun buildAuthenticationMetadata(event: AuthenticationAdapter.OnBuildAuthenticationMetadata): LocalAuthenticationMetadata {
		val config: LocalAuthConfig = event.koin.get()
		val registry: LoginProviderRegistry = event.koin.get()
		val selfRegistration = config.basic.selfRegistration

		return LocalAuthenticationMetadata(
			basic = LocalBasicMetadata(
				enabled = config.basic.enabled,
				selfRegistration = when {
					!config.basic.enabled || !selfRegistration.enabled -> null

					else -> LocalSelfRegistrationMetadata(
						enabled = selfRegistration.enabled,
						emailRegex = selfRegistration.emailRegex,
					)
				},
			),
			providers = registry.getProviders().map { (provider, config) ->
				LocalLoginProviderMetadata(
					id = provider.id,
					displayName = config.displayName ?: provider.displayName,
					icon = config.icon ?: provider.icon,
					authorizationUrl = provider.authorizationUrl(),
				)
			},
		)
	}

	override fun getMetadataJsonSchema(jsonSchemaInference: JsonSchemaInference): JsonSchema =
		jsonSchemaInference.jsonSchema<LocalAuthenticationMetadata>()

	override fun authenticationResources(koin: Koin): List<Resource> = listOf(
		localAuthResource(koin),
	)
}

data class LocalAuthConfig(
	val jwtSecret: String,
	val accessTokenExpiration: Duration = Duration.parse("P1D"),
	val refreshTokenExpiration: Duration = Duration.parse("P7D"),
	val linkMode: LinkMode = LinkMode.VERIFIED,
	val basic: BasicAuthConfig = BasicAuthConfig(),
	val providers: Map<String, LoginProviderConfig> = emptyMap(),
)

/**
 * What to do when a provider login matches an existing account by email
 */
enum class LinkMode(val mayLink: (verified: Boolean) -> Boolean) {
	/** Always link the identity to the existing account */
	ALWAYS({ true }),

	/** Link only if the provider reports the email as verified */
	VERIFIED({ it }),

	/** Never link; the login is rejected */
	NEVER({ false }),
}

data class BasicAuthConfig(
	val enabled: Boolean = true,
	val selfRegistration: LocalAuthSelfRegistrationConfig = LocalAuthSelfRegistrationConfig(),
)

data class LocalAuthSelfRegistrationConfig(
	val enabled: Boolean = true,
	val emailRegex: String = "^[a-zA-Z0-9_!#$%&'*+/=?`{|}~^.-]+@[a-zA-Z0-9.-]+$",
)

/**
 * Settings shared by every login provider
 */
data class LoginProviderConfig(
	/**
	 * the provider type, e.g. `github`; defaults to the map key
	 * set the map key to whatever you want and the `type` to something existing to create custom oauth providers
	 */
	val type: String? = null,
	val displayName: String? = null,
	val icon: String? = null,
	val linkMode: LinkMode? = null,
	val selfRegistration: Boolean = true,
)

@Single
fun provideLocalAuthConfig(configLoader: ConfigLoader): LocalAuthConfig =
	configLoader.load(AuthenticationAdapter.CONFIG_GROUP)
