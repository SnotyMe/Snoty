package me.snoty.backend.task

import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.snoty.backend.scheduling.Scheduler
import me.snoty.backend.scheduling.SnotyJob
import me.snoty.extension.error.NotFoundException
import me.snoty.extension.injection.getFromAllScopes
import me.snoty.extension.scheduling.JobSchedule
import org.koin.core.Koin
import org.koin.core.annotation.Single

@Single
class AdminTaskManager(
	private val scheduler: Scheduler,
	koin: Koin,
) {
	private val logger = KotlinLogging.logger {}

	private val tasks = koin.getFromAllScopes<AdminTaskContributor>()
		.flatMap(AdminTaskContributor::getTasks)
		.associateBy { it.name }

	fun getAllTasks() = tasks.values

	suspend fun execute(name: String) {
		val task = tasks[name] ?: throw NotFoundException("Task $name not found")

		withContext(Dispatchers.IO) {
			try {
				task.action()
			} catch (e: Exception) {
				logger.error(e) { "Encountered error while running task $name" }

				throw e
			}
		}
	}

	fun scheduleAll() {
		tasks.values
			.filter { it.schedule !is JobSchedule.Never }
			.forEach {
				val job = SnotyJob(
					recurringJobId = "admin-task.${it.name}",
					name = it.displayName,
					request = AdminTaskJobRequest(it.name),
					retries = 0,
					schedule = it.schedule,
					labels = listOf("admin-task"),
				)

				scheduler.scheduleRecurringJob(job)
			}
	}
}
