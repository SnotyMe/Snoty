package me.snoty.backend.scheduling

import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

data class SchedulingSettings(
	val executionTtl: Duration = 7.days,
	val executionCleanupCron: String = "0 3 * * *", // 3 AM every day
	val failedJobTtl: Duration = 14.days,
	val failedJobCleanupCron: String = "0 4 * * *",
)
