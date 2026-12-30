@file:Suppress("detekt:Filename")

package me.snoty.utils

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlin.time.Duration

object DurationSerializer : KSerializer<Duration> {
	override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("snoty.time.Duration", PrimitiveKind.STRING)

	override fun serialize(encoder: Encoder, value: Duration) =
		encoder.encodeString(value.toProperIsoString())

	override fun deserialize(decoder: Decoder): Duration =
		Duration.parse(decoder.decodeString())
}
