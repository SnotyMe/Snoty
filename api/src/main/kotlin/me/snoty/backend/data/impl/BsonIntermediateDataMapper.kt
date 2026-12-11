package me.snoty.backend.data.impl

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.InternalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.descriptors.serialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.encoding.decodeStructure
import kotlinx.serialization.encoding.encodeStructure
import kotlinx.serialization.serializerOrNull
import me.snoty.backend.utils.bson.coerceTo
import me.snoty.backend.utils.bson.decode
import me.snoty.backend.utils.bson.encode
import me.snoty.backend.utils.kotlinxSerializersModule
import me.snoty.extension.data.IntermediateDataMapper
import me.snoty.extension.data.impl.BsonIntermediateData
import org.bson.Document
import org.bson.codecs.DocumentCodec
import org.bson.codecs.configuration.CodecRegistry
import org.koin.core.annotation.Single
import kotlin.reflect.KClass

@Single
class BsonIntermediateDataMapper(private val codecRegistry: CodecRegistry, private val documentCodec: DocumentCodec) : IntermediateDataMapper<BsonIntermediateData>, KSerializer<BsonIntermediateData> {
    override val priority = 1000
    override fun supports(clazz: KClass<*>) = clazz == Document::class
    override val intermediateDataClass = BsonIntermediateData::class

    override fun <R : Any> deserialize(intermediateData: BsonIntermediateData, clazz: KClass<R>): R {
        if (clazz == Document::class) {
            // we've verified that `R` is `Document` thanks to the class parameter
            @Suppress("UNCHECKED_CAST")
            return intermediateData.value as R
        }

        // templated data (e.g. from the Mapper Node) is always a string - coerce to the target's schema where possible
        val document = serializerFor(clazz)
            ?.let { intermediateData.value.coerceTo(it.descriptor) }
            ?: intermediateData.value

        return codecRegistry.decode(clazz, document)
    }

    @OptIn(InternalSerializationApi::class, ExperimentalSerializationApi::class)
    private fun serializerFor(clazz: KClass<*>): KSerializer<*>? =
        kotlinxSerializersModule.getContextual(clazz) ?: clazz.serializerOrNull()

    override fun <R : Any> serialize(data: R) = BsonIntermediateData(
        when (data) {
            is Document -> data
            else -> codecRegistry.encode(data)
        },
        documentCodec
    )

    override val descriptor = buildClassSerialDescriptor("BsonIntermediateData") {
        element("value", serialDescriptor<String>())
    }

    override fun serialize(encoder: Encoder, value: BsonIntermediateData) = encoder.encodeStructure(descriptor) {
        encodeStringElement(descriptor, 0, value.value.toJson(value.documentCodec))
    }

    override fun deserialize(decoder: Decoder): BsonIntermediateData = decoder.decodeStructure(descriptor) {
        val json = decodeStringElement(descriptor, 0)
        val document = Document.parse(json, documentCodec)
        BsonIntermediateData(document, documentCodec)
    }
}
