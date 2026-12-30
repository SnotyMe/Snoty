package me.snoty.node

import kotlinx.serialization.Serializable
import org.bson.BsonReader
import org.bson.BsonWriter
import org.bson.codecs.Codec
import org.bson.codecs.DecoderContext
import org.bson.codecs.EncoderContext

interface NodeSettings

@Serializable
@Suppress("detekt:ConstructorParameterNaming")
data class EmptyNodeSettings(
	private val _empty: Boolean = true,
) : NodeSettings

@Serializable
@Suppress("detekt:ConstructorParameterNaming")
data class InvalidNodeSettings(
	private val _invalid: Boolean = true,
) : NodeSettings

object EmptyNodeSettingsCodec : Codec<EmptyNodeSettings> {
	override fun getEncoderClass(): Class<EmptyNodeSettings> = EmptyNodeSettings::class.java
	override fun encode(writer: BsonWriter?, value: EmptyNodeSettings?, encoderContext: EncoderContext?) = Unit
	override fun decode(reader: BsonReader?, decoderContext: DecoderContext?): EmptyNodeSettings = EmptyNodeSettings()
}
