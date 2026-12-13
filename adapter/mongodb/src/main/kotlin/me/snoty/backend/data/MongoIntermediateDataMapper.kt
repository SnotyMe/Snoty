package me.snoty.backend.data

import me.snoty.extension.data.IntermediateData
import me.snoty.extension.data.IntermediateDataMapperRegistry
import me.snoty.extension.data.impl.BsonIntermediateData
import org.bson.Document
import org.koin.core.annotation.Single

@Single
class MongoIntermediateDataMapper(
	private val intermediateDataMapperRegistry: IntermediateDataMapperRegistry,
) {
	fun mapToDb(data: IntermediateData): Document {
		if (data !is BsonIntermediateData) throw UnsupportedOperationException("Only BsonIntermediateData is supported")

		val mapper = intermediateDataMapperRegistry[data::class]

		return mapper.deserialize(data, Document::class)
	}

	fun mapFromDb(data: Document): IntermediateData {
		val mapper = intermediateDataMapperRegistry.getFirstCompatibleMapper(Document::class)

		return mapper.serialize(data)
	}
}
