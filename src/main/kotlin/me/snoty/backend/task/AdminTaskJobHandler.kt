package me.snoty.backend.task

import kotlinx.coroutines.runBlocking
import me.snoty.backend.scheduling.JobRequestHandler
import org.koin.core.annotation.Single

@Single
class AdminTaskJobHandler(
	private val adminTaskManager: AdminTaskManager,
) : JobRequestHandler<AdminTaskJobRequest> {
	override fun run(jobRequest: AdminTaskJobRequest) = runBlocking {
		adminTaskManager.execute(jobRequest.name)
	}
}
