import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.openapitools.generator.gradle.plugin.tasks.GenerateTask

plugins {
	kotlin("jvm")
	id("org.openapi.generator")
}

data class OpenApiClient(
	val name: String,
	val file: File,
	val packageName: String,
	/**
	 * Optional raw configuration of the OpenAPI `GenerateTask`
	 */
	var configureGeneration: GenerateTask.() -> Unit = {}
)
abstract class OpenApiExtension @Inject constructor(objects: ObjectFactory) {
	val clients: DomainObjectSet<OpenApiClient> = objects.domainObjectSet(OpenApiClient::class.java)

	fun client(name: String, file: File, packageName: String, configureGeneration: GenerateTask.() -> Unit = {}) {
		val client = OpenApiClient(
			name = name,
			file = file,
			packageName = packageName,
			configureGeneration = configureGeneration,
		)
		clients.add(client)
	}
}

val openApi = extensions.create<OpenApiExtension>("openApi")

val generatedClientDir = layout.buildDirectory.dir("generated/openapi").get().asFile

openApi.clients.all {
	val config = this
	val outDir = layout.buildDirectory.dir("generated/openapi/${config.name}")

	val displayName = config.name.replaceFirstChar { it.uppercase() }

	val task = tasks.register<GenerateTask>("generate${displayName}Client") {
		group = "openapi"
		description = "Generates the ${config.name} client from its OpenAPI spec"

		outputDir.set(outDir)
		generatorName.set("kotlin")
		library.set("jvm-ktor")

		inputSpec.set(config.file)
		packageName.set(config.packageName)

		configOptions.set(
			mapOf(
				"serializationLibrary" to "kotlinx_serialization",
				"dateLibrary" to "kotlinx-datetime",
			)
		)

		typeMappings.set(mapOf("AnyType" to "JsonElement"))
		importMappings.set(mapOf("JsonElement" to "kotlinx.serialization.json.JsonElement"))
		modelNamePrefix.set(displayName)

		// after applying the default configuration, the user may override it through the configureGeneration option
		configureGeneration()
	}

	tasks.named<KotlinCompile>("compileKotlin") {
		dependsOn(task)
	}

	sourceSets.main {
		kotlin.srcDir(task.map { it.outputDir.get().file("src/main/kotlin") })
	}
}
