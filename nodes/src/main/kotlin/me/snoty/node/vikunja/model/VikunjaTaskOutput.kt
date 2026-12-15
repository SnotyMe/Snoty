package me.snoty.node.vikunja.model

import io.vikunja.client.models.VikunjaLabel
import io.vikunja.client.models.VikunjaTask
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class VikunjaTaskOutput(
	/**
	 * Vikunja ID
	 */
	val id: Long,
	val projectId: Long,

	val title: String,
	val description: String?,
	val done: Boolean,
	val dueDate: Instant?,
	val endDate: Instant?,
	val hexColor: String?,
	val isFavorite: Boolean,
	val labels: List<VikunjaLabelOutput>,
)

@Serializable
data class VikunjaLabelOutput(
	val id: Long,
	val title: String,
	val description: String?,
	val hexColor: String?,
)

fun VikunjaTask.toOutput() = VikunjaTaskOutput(
	id = id!!,
	projectId = projectId!!,
	title = title!!,
	description = description,
	done = done!!,
	dueDate = dueDate,
	endDate = endDate,
	hexColor = hexColor,
	isFavorite = isFavorite!!,
	labels = labels?.map { it.toOutput() } ?: emptyList(),
)

fun VikunjaLabel.toOutput() = VikunjaLabelOutput(
	id = id!!,
	title = title!!,
	description = description,
	hexColor = hexColor,
)
