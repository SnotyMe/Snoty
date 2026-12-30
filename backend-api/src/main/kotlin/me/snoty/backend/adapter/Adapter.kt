package me.snoty.backend.adapter

import com.sksamuel.hoplite.ConfigLoaderBuilder
import org.jetbrains.annotations.ApiStatus
import org.koin.core.Koin
import org.koin.core.module.Module

interface Adapter {
	val supportedTypes: List<String>

	/**
	 * Preload function executed prior to selecting a database provider.
	 * Useful to autoconfigure from the environment.
	 */
	@Deprecated(
		"Use forwards-compatible variant using OnAutoconfigure instead",
		replaceWith = ReplaceWith(expression = "autoconfigure(OnAutoconfigure)"),
		level = DeprecationLevel.ERROR,
	)
	@ApiStatus.ScheduledForRemoval(inVersion = "1.0")
	fun autoconfigure(configLoader: ConfigLoaderBuilder) {}

	data class OnAutoconfigure(val configLoaderBuilder: ConfigLoaderBuilder, val koin: Koin)

	/**
	 * Preload function executed prior to selecting a database provider.
	 * Useful to autoconfigure from the environment.
	 */
	fun autoconfigure(event: OnAutoconfigure) {}

	val koinModule: Module

	data class OnLoad(val koin: Koin)
	fun onLoad(event: OnLoad) = Unit

	data class OnRegisterAlwaysOn(val koin: Koin)

	/**
	 * Register always-on components, such as additional Json Schemas or Ktor Endpoints.
	 */
	fun registerAlwaysOn(event: OnRegisterAlwaysOn) = Unit
}

val Adapter.primaryType get() = supportedTypes.firstOrNull() ?: error("Adapter $this does not support any types!")
