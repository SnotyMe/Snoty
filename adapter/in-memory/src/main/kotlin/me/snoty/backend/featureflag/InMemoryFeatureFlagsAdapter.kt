package me.snoty.backend.featureflag

import com.sksamuel.hoplite.ConfigLoaderBuilder
import me.snoty.backend.IN_MEMORY_ADAPTER_TYPE
import me.snoty.backend.adapter.Adapter
import me.snoty.extension.config.ConfigLoader
import me.snoty.extension.config.ConfigWrapper
import me.snoty.extension.config.load
import me.snoty.extension.injection.DiModule
import me.snoty.utils.config.addProperties
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

@Module
@ComponentScan
object InMemoryKoinModule

@Single
class InMemoryOpenFeatureAdapter : FeatureFlagsAdapter {
	override val supportedTypes: List<String> = listOf(IN_MEMORY_ADAPTER_TYPE)
	override val koinModule: DiModule = InMemoryKoinModule.module()

	override fun autoconfigure(event: Adapter.OnAutoconfigure) {
		autoconfigForInMemory(event.configLoaderBuilder)
	}
}

@ConfigWrapper
data class InMemoryFeatureFlagsConfigWrapper(
	val memory: InMemoryFeatureFlagsConfig = InMemoryFeatureFlagsConfig(),
)
data class InMemoryFeatureFlagsConfig(val flags: Map<String, String> = emptyMap())

private fun autoconfigForInMemory(configLoader: ConfigLoaderBuilder) {
	configLoader.addProperties(
		"${FeatureFlagsAdapter.CONFIG_GROUP}.adapter" to IN_MEMORY_ADAPTER_TYPE
	)
}

@Single
fun provideInMemoryFeatureFlagsConfig(configLoader: ConfigLoader): InMemoryFeatureFlagsConfig =
	configLoader.load<InMemoryFeatureFlagsConfigWrapper>(FeatureFlagsAdapter.CONFIG_GROUP, ::autoconfigForInMemory).memory
