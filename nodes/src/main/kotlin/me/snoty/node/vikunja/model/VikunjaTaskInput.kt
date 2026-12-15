package me.snoty.node.vikunja.model

import io.vikunja.client.models.VikunjaTask
import io.vikunja.client.models.VikunjaTaskReadOneBody
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class VikunjaTaskInput(
	/**
	 * Internal State ID - NOT the Vikunja ID!
	 */
	val id: String,
	val projectId: Long,

	val title: String,
	val description: String? = null,
	val done: Boolean = false,
	val dueDate: Instant? = null,
	val endDate: Instant? = null,
	val hexColor: String? = null,
	val isFavorite: Boolean = false,
	val labels: List<VikunjaLabelInput> = emptyList(),
)

@Serializable
data class VikunjaLabelInput(
	val id: Long,
)

fun VikunjaTaskInput.toVikunjaTask() = VikunjaTask(
	title = title,
	description = description,
	done = done,
	dueDate = dueDate,
	endDate = endDate,
	hexColor = hexColor,
	isFavorite = isFavorite,
)

fun VikunjaTaskInput.toVikunjaTaskReadOneBody() = VikunjaTaskReadOneBody(
	projectId = projectId,

	title = title,
	description = description,
	done = done,
	dueDate = dueDate,
	endDate = endDate,
	hexColor = hexColor,
	isFavorite = isFavorite,
)
