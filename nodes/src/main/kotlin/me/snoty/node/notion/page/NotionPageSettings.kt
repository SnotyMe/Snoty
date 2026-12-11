package me.snoty.node.notion.page

import kotlinx.serialization.Serializable
import me.snoty.extension.schema.FieldCensored
import me.snoty.extension.schema.FieldDefaultValue
import me.snoty.extension.schema.FieldDescription
import me.snoty.extension.schema.FieldHidden
import me.snoty.node.NodeSettings
import me.snoty.node.notion.model.NotionParent

@Serializable
data class NotionPageSettings(
	val parent: NotionParent,
	@FieldDescription("Whether to archive pages when deletions are detected.")
	@FieldDefaultValue("true")
	val archiveOnDeletion: Boolean = true,

	@FieldCensored
	@FieldHidden
	val token: String,
) : NodeSettings
