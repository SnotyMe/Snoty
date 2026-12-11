package me.snoty.utils

import me.snoty.extension.errors.InvalidIdException
import kotlin.uuid.Uuid

fun String.toUuid() = try {
	Uuid.parse(this)
} catch (e: IllegalArgumentException) {
	throw InvalidIdException(e)
}
