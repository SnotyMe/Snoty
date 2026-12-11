package me.snoty.extension.data.impl

import me.snoty.extension.data.IntermediateData
import org.bson.Document
import org.bson.codecs.DocumentCodec

data class BsonIntermediateData(override val value: Document, val documentCodec: DocumentCodec) : IntermediateData {
	override fun toString(): String = value.toJson(documentCodec)
}
