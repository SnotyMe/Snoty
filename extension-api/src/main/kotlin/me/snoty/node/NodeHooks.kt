package me.snoty.node

import me.snoty.extension.hook.LifecycleHook

fun interface NodeCreatedHook : LifecycleHook<NodeWithSettings>

fun interface NodeUpdatedHook : LifecycleHook<NodeWithSettings>

fun interface NodeDeletedHook : LifecycleHook<NodeWithSettings>
