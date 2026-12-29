package me.snoty.backend.task

import me.snoty.extension.scheduling.JobSchedule

class AdminTasksBuilder {
	private val tasks: MutableList<AdminTask> = mutableListOf()

	fun registerTask(task: AdminTask) = tasks.add(task)

	fun getTasks(): List<AdminTask> = tasks
}

fun adminTasks(block: AdminTasksBuilder.() -> Unit) =
	AdminTasksBuilder().apply(block).getTasks()

class AdminTaskBuilder(
	val name: String,
	val displayName: String,
) {
	var action: suspend () -> Unit = {}
	var schedule: JobSchedule = JobSchedule.Never

	fun build() = AdminTask(
		displayName = displayName,
		name = name,
		schedule = schedule,
		action = action,
	)
}

fun AdminTasksBuilder.adminTask(name: String, displayName: String, block: AdminTaskBuilder.() -> Unit): AdminTask {
	val task =  AdminTaskBuilder(name, displayName)
		.apply(block)
		.build()

	registerTask(task)

	return task
}
