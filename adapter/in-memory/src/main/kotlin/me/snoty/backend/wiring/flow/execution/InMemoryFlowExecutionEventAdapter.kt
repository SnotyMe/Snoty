package me.snoty.backend.wiring.flow.execution

import me.snoty.backend.IN_MEMORY_ADAPTER_TYPE
import me.snoty.backend.adapter.Adapter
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
    override val supportedTypes: List<String> = listOf(IN_MEMORY_ADAPTER_TYPE)
    override val koinModule: DiModule = InMemoryKoinModule.module()

    override fun autoconfigure(event: Adapter.OnAutoconfigure) {
        event.configLoaderBuilder.addProperties(
            "${ExecutionEventAdapter.CONFIG_GROUP}.adapter" to supportedTypes.first()
        )
    }
}
