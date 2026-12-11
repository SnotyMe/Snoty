package me.snoty.extension.state

data class Change<T1 : Any, T2 : Any>(
    val old: T1?,
    val new: T2?,
)
