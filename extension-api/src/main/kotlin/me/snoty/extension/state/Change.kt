package me.snoty.extension.state

import org.bson.Document

data class Change<T1 : Any, T2 : Any>(
    val old: T1?,
    val new: T2?,
)

fun Document.getOld(): String? = getString(Change<String, String>::old.name)
fun Document.getNew(): String? = getString(Change<String, String>::new.name)
