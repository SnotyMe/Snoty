package me.snoty.backend.notification

import io.ktor.openapi.GenericElement
import io.ktor.openapi.JsonSchema
import io.ktor.openapi.JsonSchemaInference
import io.ktor.openapi.jsonSchema
import me.snoty.extension.notification.NotificationAttribute
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single

/**
 * Manually registers the NotificationAttribute enum schema using the keys as the constant values
 * This allows the Frontend to generate an enum with the correct keys
 */
@Single
@Named("NotificationAttributeJsonSchema")
fun provideNotificationAttributeEnumSchema(jsonSchemaInference: JsonSchemaInference): JsonSchema {
	val inferred = jsonSchemaInference.jsonSchema<NotificationAttribute>()

	// for some reason, the title is not being set automatically - maybe because the compiler plugin is missing from the api module
	// couldn't care less rn
	return inferred.copy(
		title = NotificationAttribute::class.simpleName,
		enum = NotificationAttribute.entries.map {
			GenericElement(it.key)
		},
	)
}
