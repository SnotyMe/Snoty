package me.snoty.extension.hook

fun interface LifecycleHook<in T : Any> {
    suspend operator fun invoke(data: T)
}
