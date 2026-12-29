package me.snoty.backend.database.sql.tasks

import io.github.oshai.kotlinlogging.KotlinLogging
import me.snoty.backend.scheduling.SchedulingSettings
import me.snoty.backend.task.AdminTask
import me.snoty.backend.task.AdminTaskContributor
import me.snoty.backend.task.adminTask
import me.snoty.backend.task.adminTasks
import me.snoty.backend.wiring.flow.execution.SqlFlowExecutionService
import me.snoty.extension.scheduling.JobSchedule
import org.koin.core.annotation.Single
import kotlin.time.Clock

@Single
class SqlAdminTasks(
	private val schedulingSettings: SchedulingSettings,
	private val flowExecutionService: SqlFlowExecutionService,
) : AdminTaskContributor {
	private val logger = KotlinLogging.logger {}

	override fun getTasks(): List<AdminTask> = adminTasks {
		adminTask("deleteExpiredFlowExecutions", "Delete expired Flow Executions") {
			schedule = JobSchedule.Cron(schedulingSettings.executionCleanupCron)

			action = suspend {
				val cutoff = Clock.System.now() - schedulingSettings.executionTtl

				val deleted = flowExecutionService.deleteBefore(cutoff)
				logger.info { "Deleted $deleted expired Flow Executions" }
			}
		}
	}
}
