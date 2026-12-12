package me.snoty.backend.scheduling

import me.snoty.extension.scheduling.JobTriggerResult

interface Scheduler {
	fun start()

	fun triggerJob(job: SnotyJob): JobTriggerResult?
	fun scheduleRecurringJob(job: SnotyJob)
	fun deleteRecurringJob(id: String)

	fun pendingJobForRecurringJobExists(id: String): Boolean
}
