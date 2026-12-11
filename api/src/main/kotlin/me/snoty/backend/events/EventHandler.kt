package me.snoty.backend.events

import me.snoty.extension.hook.HookRegistry

interface EventHandler {
	fun handleInitializationEvent(hookRegistry: HookRegistry) {}
}
