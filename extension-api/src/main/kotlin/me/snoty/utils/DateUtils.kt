package me.snoty.utils

import me.snoty.extension.errors.NodeFailureException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException as JavaDateTimeParseException

class DateTimeParseException(type: String, message: String) : NodeFailureException(title = "Invalid $type: $message")

object DateUtils {
	fun parseIsoDate(date: String): LocalDate {
		return try {
			LocalDate.parse(date, DateTimeFormatter.ISO_DATE)
		} catch (e: JavaDateTimeParseException) {
			throw DateTimeParseException(type = "date", e.message ?: "Unknown error")
		}
	}
}

object DateTimeUtils {
	fun parseIsoDateTime(dateTime: String): LocalDateTime {
		return try {
			LocalDateTime.parse(dateTime, DateTimeFormatter.ISO_DATE_TIME)
		} catch (e: JavaDateTimeParseException) {
			throw DateTimeParseException(type = "date time", e.message ?: "Unknown error")
		}
	}
}
