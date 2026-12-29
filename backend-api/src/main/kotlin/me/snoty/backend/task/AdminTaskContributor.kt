package me.snoty.backend.task

interface AdminTaskContributor {
	fun getTasks(): List<AdminTask>
}
