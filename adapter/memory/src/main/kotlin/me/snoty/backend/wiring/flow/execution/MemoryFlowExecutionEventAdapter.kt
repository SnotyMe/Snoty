package me.snoty.backend.wiring.flow.execution

import me.snoty.backend.MEMORY_ADAPTER_TYPE
import me.snoty.backend.adapter.Adapter
import me.snoty.extension.injection.DiModule
import me.snoty.utils.config.addProperties
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single

@Module
@ComponentScan
object MemoryKoinModule

@Single
class MemoryExecutionEventAdapter : ExecutionEventAdapter {
    override val supportedTypes: List<String> = listOf(MEMORY_ADAPTER_TYPE)
    override val koinModule: DiModule = MemoryKoinModule.module()

    override fun autoconfigure(event: Adapter.OnAutoconfigure) {
        event.configLoaderBuilder.addProperties(
            "${ExecutionEventAdapter.CONFIG_GROUP}.adapter" to supportedTypes.first()
        )
    }
}
