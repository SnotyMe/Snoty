package me.snoty.node.reshape

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import me.snoty.extension.schema.Language
import kotlin.reflect.KClass
import kotlin.uuid.Uuid

/**
 * Serializes a concrete subtype via its sealed base serializer, so the class discriminator is always written.
 * Base is passed lazily to avoid init cycles (ReshapeField <-> FieldEntry are mutually recursive).
 */
abstract class SubtypeAsPolymorphicSerializer<B : Any, T : B>(
	private val base: () -> KSerializer<B>,
	private val klass: KClass<T>,
) : KSerializer<T> {
	override val descriptor: SerialDescriptor get() = base().descriptor

	override fun serialize(encoder: Encoder, value: T) =
		encoder.encodeSerializableValue(base(), value)

	override fun deserialize(decoder: Decoder): T {
		val value = decoder.decodeSerializableValue(base())
		if (!klass.isInstance(value)) throw SerializationException(
			"Expected ${klass.simpleName}, got ${value::class.simpleName}",
		)
		@Suppress("UNCHECKED_CAST")
		return value as T
	}
}

object ReshapeFieldObjectSerializer : SubtypeAsPolymorphicSerializer<ReshapeField, ReshapeField.Object>(
	{ ReshapeField.serializer() },
	ReshapeField.Object::class,
)
object FieldEntryArraySerializer : SubtypeAsPolymorphicSerializer<FieldEntry, FieldEntry.Array>(
	{ FieldEntry.serializer() },
	FieldEntry.Array::class,
)
object FieldEntryObjectSerializer : SubtypeAsPolymorphicSerializer<FieldEntry, FieldEntry.Object>(
	{ FieldEntry.serializer() },
	FieldEntry.Object::class,
)

@Serializable
sealed interface ReshapeField {
	@Serializable
	@SerialName("Value")
	data class Value(
		val template: @Language("liquid") String,
	) : ReshapeField

	@Serializable
	@SerialName("Array")
	data class Array(
		val fields: List<@Serializable(with = FieldEntryArraySerializer::class) FieldEntry.Array> = emptyList(),
	) : ReshapeField

	@Serializable
	@SerialName("Object")
	data class Object(
		val fields: List<@Serializable(with = FieldEntryObjectSerializer::class) FieldEntry.Object> = emptyList(),
	) : ReshapeField
}

@Serializable
sealed interface FieldEntry {
	val id: Uuid
	val field: ReshapeField

	@Serializable
	@SerialName("ArrayEntry")
	data class Array(override val id: Uuid, override val field: ReshapeField) : FieldEntry

	@Serializable
	@SerialName("ObjectEntry")
	data class Object(override val id: Uuid, val name: String, override val field: ReshapeField) : FieldEntry
}
