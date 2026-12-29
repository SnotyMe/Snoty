package me.snoty.backend.scheduling

import me.snoty.extension.scheduling.JobSchedule
import kotlin.time.Duration.Companion.minutes
import org.jobrunr.jobs.lambdas.JobRequest as JobRunrRequest
import org.jobrunr.jobs.lambdas.JobRequestHandler as JobRunrRequestHandler

typealias JobRequest = JobRunrRequest
typealias JobRequestHandler<R> = JobRunrRequestHandler<R>

val DEFAULT_SCHEDULE = JobSchedule.Recurring(15.minutes)

data class SnotyJob(
	val name: String,
	val retries: Int,
	val schedule: JobSchedule = DEFAULT_SCHEDULE,
	val recurringJobId: String? = null,
	val request: JobRequest,
	@IntroducedAt("1.1") val labels: List<String> = emptyList(),
)
