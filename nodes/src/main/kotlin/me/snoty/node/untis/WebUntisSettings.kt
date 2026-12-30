package me.snoty.node.untis

import me.snoty.extension.schema.FieldCensored
import me.snoty.node.NodeSettings

interface WebUntisSettings : NodeSettings {
	val baseUrl: String
	val school: String
	val username: String

	@FieldCensored
	val appSecret: String
}
