package me.snoty.backend.wiring.flow

import me.snoty.core.flow.Workflow
import me.snoty.extension.hook.LifecycleHook

fun interface FlowCreatedHook : LifecycleHook<Workflow>

fun interface FlowUpdatedHook : LifecycleHook<Workflow>

fun interface FlowDeletedHook : LifecycleHook<Workflow>
