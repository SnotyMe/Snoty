package me.snoty.backend.task

import kotlinx.serialization.Serializable
import me.snoty.backend.scheduling.JobRequest

@Serializable
data class AdminTaskJobRequest(
	val name: String,
) : JobRequest {
	override fun getJobRequestHandler() = AdminTaskJobHandler::class.java
}
