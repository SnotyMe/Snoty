package me.snoty.extension.scheduling

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Duration

@Serializable
sealed interface JobSchedule {
	@Serializable
	@SerialName("recurring")
	data class Recurring(val interval: Duration) : JobSchedule

	@Serializable
	@SerialName("cron")
	data class Cron(val expression: String) : JobSchedule

	@Serializable
	@SerialName("never")
	object Never : JobSchedule
}
