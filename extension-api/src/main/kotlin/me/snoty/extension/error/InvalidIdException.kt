package me.snoty.extension.error

class InvalidIdException(override val cause: Exception) : BadRequestException("Invalid ID format")
