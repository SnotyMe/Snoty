package me.snoty.backend.utils.bson

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toKotlinLocalDateTime
import me.snoty.backend.utils.kotlinxSerializersModule
import me.snoty.backend.wiring.node.state.ChangeCodec
import me.snoty.backend.wiring.node.state.DiffResultCodec
import me.snoty.extension.state.Change
import me.snoty.extension.state.DiffResult
import me.snoty.node.EmptyNodeSettings
import me.snoty.node.EmptyNodeSettingsCodec
import org.bson.BsonDateTime
import org.bson.BsonReader
import org.bson.BsonWriter
import org.bson.codecs.BsonTypeClassMap
import org.bson.codecs.Codec
import org.bson.codecs.DecoderContext
import org.bson.codecs.EncoderContext
import org.bson.codecs.configuration.CodecProvider
import org.bson.codecs.configuration.CodecRegistries
import org.bson.codecs.configuration.CodecRegistry
import org.bson.codecs.kotlinx.KotlinSerializerCodecProvider
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single
import kotlin.time.Instant
import java.time.LocalDateTime as JavaLocalDateTime
import java.time.ZoneOffset as JavaZoneOffset
import org.bson.UuidRepresentation as UUIDRepresentation
import org.bson.codecs.UuidCodec as UUIDCodec

class LocalDateTimeCodec : Codec<LocalDateTime> {
	override fun encode(writer: BsonWriter, value: LocalDateTime, encoderContext: EncoderContext) {
		writer.writeDateTime(value.toInstant(TimeZone.UTC).toEpochMilliseconds())
	}

	override fun getEncoderClass(): Class<LocalDateTime> = LocalDateTime::class.java

	override fun decode(reader: BsonReader, decoderContext: DecoderContext): LocalDateTime =
		fromEpochTimeMillis(reader.readDateTime())
}

fun BsonDateTime.decode(): LocalDateTime = fromEpochTimeMillis(value)

@Suppress("detekt:MagicNumber") // will be fixed some time
fun fromEpochTimeMillis(dateTime: Long) =
	JavaLocalDateTime.ofEpochSecond(
		dateTime / 1000,
		(dateTime % 1000).toInt() * 1_000_000,
		JavaZoneOffset.UTC,
	).toKotlinLocalDateTime()

class InstantCodec : Codec<Instant> {
	override fun encode(writer: BsonWriter, value: Instant, encoderContext: EncoderContext) {
		writer.writeDateTime(value.toEpochMilliseconds())
	}

	override fun getEncoderClass(): Class<Instant> = Instant::class.java

	override fun decode(reader: BsonReader, decoderContext: DecoderContext): Instant =
		Instant.fromEpochMilliseconds(reader.readDateTime())
}

data class CodecRegistryProvider(
	val registry: CodecRegistry,
	val priority: Int = 0,
)

@Single
@Named("apiCodecProvider")
fun provideApiCodec(bsonTypeMap: BsonTypeClassMap) = CodecRegistryProvider(
	CodecRegistries.fromRegistries(
		CodecRegistries.fromCodecs(UuidCodec, UUIDCodec(UUIDRepresentation.STANDARD), LocalDateTimeCodec(), InstantCodec()),
		CodecRegistries.fromProviders(KotlinSerializerCodecProvider(kotlinxSerializersModule)),
		nodeApiCodecModule(bsonTypeMap),
	),
)

@Suppress("UNCHECKED_CAST")
fun nodeApiCodecModule(bsonTypeClassMap: BsonTypeClassMap): CodecRegistry =
	CodecRegistries.fromProviders(object : CodecProvider {
		override fun <T : Any> get(clazz: Class<T>, registry: CodecRegistry): Codec<T>? =
			when (clazz) {
				Change::class.java -> ChangeCodec(registry, bsonTypeClassMap)
				EmptyNodeSettings::class.java -> EmptyNodeSettingsCodec
				else -> null
			} as? Codec<T> ?: when {
				DiffResult::class.java.isAssignableFrom(clazz) -> DiffResultCodec(
					registry,
					provideDocumentCodec(registry, bsonTypeClassMap),
				)

				else -> null
			} as? Codec<T>
	})
