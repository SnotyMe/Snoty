package me.snoty.backend.hooks.impl

import me.snoty.extension.hook.LifecycleHook
import org.koin.core.Koin

/**
 * Starts between registering Extensions and starting the business logic (REST API & scheduler).
 */
fun interface PreBusinessStartupHook : LifecycleHook<Koin>
