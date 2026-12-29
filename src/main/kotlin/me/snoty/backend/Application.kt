package me.snoty.backend

import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.coroutineScope
import me.snoty.ExtensionApiKoinModule
import me.snoty.backend.extension.ExtensionContributorLookup
import me.snoty.backend.hooks.impl.PreBusinessStartupHook
import me.snoty.backend.scheduling.Scheduler
import me.snoty.backend.server.KtorServer
import me.snoty.backend.task.AdminTaskManager
import me.snoty.backend.wiring.node.NodeHandlerContributorLookup
import me.snoty.extension.hook.HookRegistry
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.KoinApplication
import org.koin.core.annotation.Module
import org.koin.core.annotation.Single
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

@Module
@ComponentScan
class ApplicationKoinModule

@KoinApplication(modules = [BackendApiKoinModule::class, ExtensionApiKoinModule::class, ApplicationKoinModule::class])
@Single
class Application : KoinComponent {
	val logger = KotlinLogging.logger {}

	suspend fun start() = coroutineScope {
		get<ExtensionContributorLookup>().loadAndRegisterExtensions()

		// register all node handlers
		get<NodeHandlerContributorLookup>().loadAndRegisterNodeHandlers()

		// application is initialized but no business logic is running yet
		get<HookRegistry>().executeHooks(PreBusinessStartupHook::class, getKoin())

		// now that the application is initialized, start the scheduler
		get<Scheduler>().start()

		// schedule all recurring admin tasks
		get<AdminTaskManager>().scheduleAll()

		// final step: running the ktor server
		// this is the last step so health checks only pass once everything is up and running
		get<KtorServer>().start(wait = false)
	}
}
