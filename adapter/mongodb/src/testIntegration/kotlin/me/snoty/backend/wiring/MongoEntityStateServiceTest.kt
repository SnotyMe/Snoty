package me.snoty.backend.wiring

import io.mockk.mockk
import me.snoty.backend.database.mongo.MongoTest
import me.snoty.backend.database.mongo.toNodeId
import me.snoty.backend.utils.bson.bsonTypeClassMap
import me.snoty.backend.wiring.flow.MongoFlowService
import me.snoty.backend.wiring.node.MongoNodeService
import me.snoty.backend.wiring.node.state.MongoEntityStateService
import me.snoty.backend.wiring.node.state.provideStateCodecRegistry
import org.bson.types.ObjectId

class MongoEntityStateServiceTest : EntityStateServiceSpec({ ObjectId().toNodeId() }) {
	private val mongoDB = MongoTest.getMongoDatabase {}
	override val service = MongoEntityStateService(
		mongoDB,
		nodeType,
		hookRegistry = mockk(relaxed = true),
		codecRegistry = provideStateCodecRegistry(bsonTypeClassMap(), mongoDB.codecRegistry),
	)
	override val nodeService = MongoNodeService(mongoDB, mockk())
	override val flowService = MongoFlowService(mongoDB, mockk(relaxed = true))
}
