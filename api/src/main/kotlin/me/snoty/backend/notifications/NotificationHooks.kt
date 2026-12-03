package me.snoty.backend.notifications

import me.snoty.backend.hooks.LifecycleHook

fun interface NotificationSentHook : LifecycleHook<Notification>
