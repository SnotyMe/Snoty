package me.snoty.backend.featureflag

import com.sksamuel.hoplite.ConfigLoaderBuilder
import me.snoty.backend.MEMORY_ADAPTER_TYPE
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
object MemoryKoinModule

@Single
class MemoryOpenFeatureAdapter : FeatureFlagsAdapter {
	override val supportedTypes: List<String> = listOf(MEMORY_ADAPTER_TYPE)
	override val koinModule: DiModule = MemoryKoinModule.module()

	override fun autoconfigure(event: Adapter.OnAutoconfigure) {
		autoconfigForMemory(event.configLoaderBuilder)
	}
}

@ConfigWrapper
data class MemoryFeatureFlagsConfigWrapper(
	val memory: MemoryFeatureFlagsConfig = MemoryFeatureFlagsConfig(),
)
data class MemoryFeatureFlagsConfig(val flags: Map<String, String> = emptyMap())

private fun autoconfigForMemory(configLoader: ConfigLoaderBuilder) {
	configLoader.addProperties(
		"${FeatureFlagsAdapter.CONFIG_GROUP}.adapter" to MEMORY_ADAPTER_TYPE,
	)
}

@Single
fun provideMemoryFeatureFlagsConfig(configLoader: ConfigLoader): MemoryFeatureFlagsConfig =
	configLoader.load<MemoryFeatureFlagsConfigWrapper>(FeatureFlagsAdapter.CONFIG_GROUP, ::autoconfigForMemory).memory
