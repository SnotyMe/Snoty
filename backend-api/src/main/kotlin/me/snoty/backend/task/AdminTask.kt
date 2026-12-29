package me.snoty.backend.task

import me.snoty.extension.scheduling.JobSchedule

data class AdminTask(
	val displayName: String,
	val name: String,
	val schedule: JobSchedule = JobSchedule.Never,
	val action: suspend () -> Unit = {},
)
