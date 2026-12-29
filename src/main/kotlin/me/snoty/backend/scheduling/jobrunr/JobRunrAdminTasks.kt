package me.snoty.backend.scheduling.jobrunr

import io.github.oshai.kotlinlogging.KotlinLogging
import me.snoty.backend.scheduling.SchedulingSettings
import me.snoty.backend.task.AdminTaskContributor
import me.snoty.backend.task.adminTask
import me.snoty.backend.task.adminTasks
import me.snoty.extension.scheduling.JobSchedule
import org.jobrunr.jobs.states.StateName
import org.jobrunr.storage.StorageProvider
import org.koin.core.annotation.Single
import kotlin.time.Clock
import kotlin.time.toJavaInstant

@Single
class JobRunrAdminTasks(
	private val storageProvider: StorageProvider,
	private val schedulingSettings: SchedulingSettings,
) : AdminTaskContributor {
	private val logger = KotlinLogging.logger {}

	override fun getTasks() = adminTasks {
		adminTask("deleteFailedJobs", "Delete failed jobs") {
			schedule = JobSchedule.Cron(schedulingSettings.failedJobCleanupCron)

			action = ::deleteFailedJobs
		}
	}

	private fun deleteFailedJobs() {
		val before = Clock.System.now() - schedulingSettings.failedJobTtl
		val deleted = storageProvider.deleteJobsPermanently(StateName.FAILED, before.toJavaInstant())
		logger.info { "Deleted $deleted failed jobs" }
	}
}
