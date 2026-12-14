package me.snoty.backend.data

import me.snoty.extension.data.IntermediateData
import me.snoty.extension.data.impl.BsonIntermediateData
import org.bson.Document
import org.koin.core.annotation.Single

@Single
class MongoIntermediateDataMapper {
	fun mapToDb(data: IntermediateData): Document {
		if (data !is BsonIntermediateData) throw UnsupportedOperationException("Only BsonIntermediateData is supported")

		return data.value
	}
}
