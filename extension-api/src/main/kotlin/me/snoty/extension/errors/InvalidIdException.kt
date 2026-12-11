package me.snoty.extension.errors

import me.snoty.utils.http.BadRequestException

class InvalidIdException(override val cause: Exception) : BadRequestException("Invalid ID format")
