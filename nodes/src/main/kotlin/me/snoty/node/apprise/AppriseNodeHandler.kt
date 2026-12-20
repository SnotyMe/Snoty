package me.snoty.node.apprise

import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.http.*
import me.snoty.extension.config.ConfigLoader
import me.snoty.extension.credential.resolve
import me.snoty.extension.data.NodeInput
import me.snoty.extension.data.NodeOutput
import me.snoty.extension.data.eachWithSettings
import me.snoty.extension.error.fail
import me.snoty.extension.schema.NoSchema
import me.snoty.node.*
import me.snoty.node.metadata.NodeStereotype
import me.snoty.utils.orNull
import org.koin.core.annotation.Single

@RegisterNode(
	name = "apprise",
	displayName = "Apprise",
	icon = Icon(name = "selfhst-apprise"),
	stereotype = NodeStereotype.END,
	settingsType = AppriseSettings::class,
	inputType = AppriseInput::class,
	outputType = NoSchema::class,
)
@Single
class AppriseNodeHandler(
	private val httpClient: HttpClient,
	configLoader: ConfigLoader,
) : NodeHandler {
	private val globalConfig = loadAppriseConfig(configLoader)

	context(_: NodeHandleContext)
	override suspend fun process(
		node: NodeWithSettings,
		input: NodeInput,
	): NodeOutput = eachWithSettings<AppriseInput, AppriseSettings>(input, node) { input, settings ->
		val cred = settings.credentials.resolve(node.userId)

		val userServerUrl = cred.serverUrl.orNull()
		val useGlobal = userServerUrl == null

		val base = when {
			useGlobal -> globalConfig?.serverUrl
			else -> userServerUrl
		}?.removeSuffix("/") ?: fail("Apprise needs a Server URL", "Please configure it in the Apprise Credential")

		val key = cred.configKey.orNull()

		val request = input.toAppriseRequest(cred)

		val url = when {
			key != null -> "$base/notify/$key"
			request.urls?.isNotEmpty() == true -> "$base/notify/"
			else -> fail("Apprise needs either Apprise URLs or a config key")
		}

		httpClient.post(url) {
			contentType(ContentType.Application.Json)

			when {
				useGlobal -> globalConfig?.token
				else -> cred.token.orNull()
			}?.let(::bearerAuth)

			setBody(request)
		}
	}
}
