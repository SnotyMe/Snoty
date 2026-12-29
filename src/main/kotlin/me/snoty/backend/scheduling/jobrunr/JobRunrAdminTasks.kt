package me.snoty.backend.scheduling.jobrunr

import me.snoty.backend.task.AdminTaskContributor
import me.snoty.backend.task.adminTask
import me.snoty.backend.task.adminTasks
import org.jobrunr.jobs.states.StateName
import org.jobrunr.storage.StorageProvider
import org.koin.core.annotation.Single
import java.time.Instant as JavaInstant

@Single
class JobRunrAdminTasks(private val storageProvider: StorageProvider) : AdminTaskContributor {
	private fun deleteFailedJobs() {
		storageProvider.deleteJobsPermanently(StateName.FAILED, JavaInstant.now())
	}

	override fun getTasks() = adminTasks {
		adminTask("deleteFailedJobs", "Delete failed jobs") {
			action = ::deleteFailedJobs
		}
	}
}
