@file:Suppress("detekt:Filename")

package me.snoty.extension.notification

import me.snoty.extension.hook.LifecycleHook

fun interface NotificationSentHook : LifecycleHook<Notification>
