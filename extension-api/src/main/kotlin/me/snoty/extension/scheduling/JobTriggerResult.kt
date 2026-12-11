package me.snoty.extension.scheduling

import kotlinx.serialization.Serializable

@Serializable
data class JobTriggerResult(
    val jobId: String,
)
