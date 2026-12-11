package me.snoty.backend.authentication.oidc

import io.ktor.http.*
import io.ktor.openapi.*
import io.ktor.server.auth.*
import me.snoty.backend.authentication.AuthenticationAdapter
import me.snoty.backend.authentication.Role
import me.snoty.extension.config.ConfigLoader
import me.snoty.extension.config.load
import me.snoty.backend.server.routing.Resource
import me.snoty.extension.injection.DiModule
import org.koin.core.Koin
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

@Module
@ComponentScan
object OidcKoinModule

const val OIDC_ADAPTER_TYPE = "oidc"
private const val CONFIG_KEY = "${AuthenticationAdapter.CONFIG_GROUP}.${OIDC_ADAPTER_TYPE}"

@Single
class OidcAdapter : AuthenticationAdapter {
    override val supportedTypes: List<String> = listOf(OIDC_ADAPTER_TYPE)
	override val koinModule: DiModule = OidcKoinModule.module()

	override suspend fun buildAuthenticationMetadata(event: AuthenticationAdapter.OnBuildAuthenticationMetadata): OidcAuthenticationMetadata {
		val oidcConfig = event.koin.get<OidcConfig>()
		return OidcAuthenticationMetadata(
			authUrl = oidcConfig.authUrl,
			tokenUrl = oidcConfig.tokenUrl,
			logoutUrl = oidcConfig.logoutUrl,
			clientId = oidcConfig.clientId,
			publicClientId = oidcConfig.publicClientId,
		)
	}

	override fun getMetadataJsonSchema(jsonSchemaInference: JsonSchemaInference): JsonSchema =
		jsonSchemaInference.jsonSchema<OidcAuthenticationMetadata>()

	override fun authenticationResources(koin: Koin): List<Resource> = listOf(
		oidcAuthenticationResource(koin, forOpenApi = true),
	)
}

data class OidcConfig(
	val issuerUrl: String,
	val oidcUrl: String = issuerUrl,
	val authUrl: String = "$oidcUrl/auth",
	val logoutUrl: String = "$oidcUrl/logout",
	val tokenUrl: String = "$oidcUrl/token",
	val certUrl: String = "$oidcUrl/certs",
	val userInfoUrl: String = "$oidcUrl/userinfo",
	val clientId: String,
	val publicClientId: String? = null,
	val clientSecret: String,
	val claimMappings: ClaimMapping = ClaimMapping(),
	val roleMappings: RoleMapping = mapOf(
		"snoty-admin" to Role.ADMIN.name,
	),
)

data class ClaimMapping(
	val email: String = "email",
	val displayName: String = "name",
	val roles: String = "groups",
)

/**
 * Key: External Group
 * Value: Snoty Group
 */
typealias RoleMapping = Map<String, String>

@Single
fun provideOidcConfig(configLoader: ConfigLoader): OidcConfig =
	configLoader.load(CONFIG_KEY)

@Single
fun provideOidcServerSettings(oidcConfig: OidcConfig) = OAuthServerSettings.OAuth2ServerSettings(
	name = OIDC,
	authorizeUrl = oidcConfig.authUrl,
	accessTokenUrl = oidcConfig.tokenUrl,
	clientId = oidcConfig.clientId,
	clientSecret = oidcConfig.clientSecret,
	accessTokenRequiresBasicAuth = false,
	requestMethod = HttpMethod.Post,
	defaultScopes = listOf("openid")
)
