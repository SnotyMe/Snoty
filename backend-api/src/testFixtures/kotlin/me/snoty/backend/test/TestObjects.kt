package me.snoty.backend.test

import me.snoty.backend.build.BuildInfo
import me.snoty.backend.data.impl.BsonIntermediateDataMapper
import me.snoty.backend.utils.bson.bsonTypeClassMap
import me.snoty.backend.utils.bson.provideApiCodec
import me.snoty.backend.utils.bson.provideCodecRegistry
import me.snoty.backend.wiring.data.IntermediateDataMapperRegistryImpl
import me.snoty.core.node.NodeType
import me.snoty.extension.config.ApplicationMode
import me.snoty.extension.config.Config
import me.snoty.extension.config.Environment
import me.snoty.extension.data.impl.SimpleIntermediateDataMapper
import me.snoty.node.EmptyNodeSettings
import me.snoty.node.NodeSettings
import me.snoty.node.metadata.NodeMetadata
import me.snoty.node.metadata.NodeStereotype
import org.bson.Document
import org.bson.codecs.DocumentCodec
import org.bson.codecs.configuration.CodecRegistries
import org.bson.codecs.configuration.CodecRegistry
import kotlin.reflect.KClass
import kotlin.time.Clock

val TestConfig = Config(
	environment = Environment.TEST,
	applicationMode = ApplicationMode.BACKEND,
	publicHost = "http://localhost:8080",
	frontendUrl = "http://localhost:3000",
)

class TestConfigBuilder(block: TestConfigBuilder.() -> Unit) {
	var environment: Environment = Environment.TEST
	var publicHost: String = "http://localhost:8080"

	init {
		block()
	}

	fun build() = Config(
		environment = environment,
		applicationMode = ApplicationMode.BACKEND,
		publicHost = publicHost,
	)
}

fun buildTestConfig(block: TestConfigBuilder.() -> Unit)
	= TestConfigBuilder(block).build()

val TestCodecRegistry: CodecRegistry = CodecRegistries.fromRegistries(
	provideCodecRegistry(provideApiCodec(bsonTypeClassMap()))
)

val IntermediateDataMapperRegistry = IntermediateDataMapperRegistryImpl(
	listOf(
		BsonIntermediateDataMapper(TestCodecRegistry, TestCodecRegistry.get(Document::class.java) as DocumentCodec),
		SimpleIntermediateDataMapper()
	)
)

fun nodeMetadata(
	type: NodeType,
	stereotype: NodeStereotype = NodeStereotype.MIDDLE,
	settingsClass: KClass<out NodeSettings> = EmptyNodeSettings::class,
) = NodeMetadata(
	type = type,
	displayName = "Test Node",
	stereotype = stereotype,
	settings = emptyList(),
	settingsClass = settingsClass,
	input = null,
	output = null
)

fun nodeMetadata(
	name: String,
	stereotype: NodeStereotype = NodeStereotype.MIDDLE,
	settingsClass: KClass<out NodeSettings> = EmptyNodeSettings::class,
) = nodeMetadata(
	type = NodeType(name),
	stereotype,
	settingsClass,
)

val TestBuildInfo = BuildInfo(
	gitBranch = "<test>",
	gitCommit = "<test>",
	gitCommitDate = Clock.System.now(),
	buildDate = Clock.System.now(),
	version = "<test>",
	application = "snoty-backend"
)
