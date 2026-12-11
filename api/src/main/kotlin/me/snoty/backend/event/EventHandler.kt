package me.snoty.backend.event

import me.snoty.extension.hook.HookRegistry

interface EventHandler {
	fun handleInitializationEvent(hookRegistry: HookRegistry) {}
}
