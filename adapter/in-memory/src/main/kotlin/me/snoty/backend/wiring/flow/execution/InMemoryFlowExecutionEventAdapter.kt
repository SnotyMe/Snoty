package me.snoty.backend.wiring.flow.execution

import com.sksamuel.hoplite.ConfigLoaderBuilder
import me.snoty.extension.injection.DiModule
import me.snoty.utils.config.addProperties
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

@Module
@ComponentScan
object InMemoryKoinModule

@Single
class InMemoryExecutionEventAdapter : ExecutionEventAdapter {
    override val supportedTypes: List<String> = listOf("in-memory")
    override val koinModule: DiModule = InMemoryKoinModule.module()

    override fun autoconfigure(configLoader: ConfigLoaderBuilder) {
        configLoader.addProperties(
            "${ExecutionEventAdapter.CONFIG_GROUP}.adapter" to supportedTypes.first()
        )
    }
}
