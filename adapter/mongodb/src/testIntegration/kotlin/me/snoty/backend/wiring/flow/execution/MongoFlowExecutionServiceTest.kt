package me.snoty.backend.wiring.flow.execution

import io.mockk.mockk
import me.snoty.backend.data.MongoIntermediateDataMapper
import me.snoty.backend.database.mongo.MongoTest
import me.snoty.backend.test.IntermediateDataMapperRegistry
import me.snoty.backend.test.TestCodecRegistry
import me.snoty.backend.wiring.flow.FlowFeatureFlags
import me.snoty.backend.wiring.flow.MongoFlowService
import me.snoty.backend.wiring.node.MongoNodeService
import me.snoty.backend.wiring.node.NodeSettingsDeserializationServiceImpl
import org.bson.types.ObjectId

class MongoFlowExecutionServiceTest : FlowExecutionServiceSpec({ ObjectId().toString() }) {
	private val mongoDB = MongoTest.getMongoDatabase {}
	private val  settingsDeserializationService = NodeSettingsDeserializationServiceImpl(mockk(), TestCodecRegistry)

	override val nodeService = MongoNodeService(
		db = mongoDB,
		settingsDeserializationService = settingsDeserializationService
	)
	override val flowService = MongoFlowService(
		db = mongoDB,
		settingsDeserializationService = settingsDeserializationService
	)
	override val service = MongoFlowExecutionService(
		intermediateDataMapper = MongoIntermediateDataMapper(IntermediateDataMapperRegistry),
		db = mongoDB,
		featureFlags = FlowFeatureFlags(mockk())
	)
}
