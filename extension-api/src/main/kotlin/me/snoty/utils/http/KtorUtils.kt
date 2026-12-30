package me.snoty.utils.http

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.engine.okhttp.OkHttpConfig
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.response.respond
import me.snoty.extension.error.HttpStatusException
import kotlin.reflect.KProperty1
import kotlin.reflect.full.declaredMemberProperties
import kotlin.reflect.jvm.isAccessible

@Suppress("UNCHECKED_CAST")
private val userConfigField: KProperty1<HttpClient, HttpClientConfig<OkHttpConfig>> = HttpClient::class.declaredMemberProperties
	.single { it.name == "userConfig" }
	.apply {
		isAccessible = true
	} as KProperty1<HttpClient, HttpClientConfig<OkHttpConfig>>

/**
 * Creates a clone of this HttpClient with the same configuration.
 *
 * Difference to [config]:
 * - Creates a fresh new HttpClient instance that simply copies the old config
 * - Necessary for configurations that affect the underlying engine, which only gets its configuration when the HttpClient is created
 */
fun HttpClient.clone(block: HttpClientConfig<OkHttpConfig>.() -> Unit = {}): HttpClient {
	val oldConfig = userConfigField.get(this)

	return HttpClient(OkHttp) {
		this.plusAssign(oldConfig)
		block()
	}
}

suspend fun <E : HttpStatusException> ApplicationCall.respondStatus(status: E) {
	respond(status.code, status as HttpStatusException)
}

/**
 * Mirrored from io/ktor/client/plugins/HttpRedirect.kt
 */
fun HttpStatusCode.isRedirect(): Boolean = when (value) {
	HttpStatusCode.MovedPermanently.value,
	HttpStatusCode.Found.value,
	HttpStatusCode.TemporaryRedirect.value,
	HttpStatusCode.PermanentRedirect.value,
	HttpStatusCode.SeeOther.value,
	-> true

	else -> false
}
