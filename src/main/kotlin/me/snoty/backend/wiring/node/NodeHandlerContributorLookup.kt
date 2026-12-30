package me.snoty.backend.wiring.node

import com.sksamuel.hoplite.ConfigFailure
import io.github.oshai.kotlinlogging.KotlinLogging
import me.snoty.backend.adapter.AdapterConfig
import me.snoty.backend.utils.simpleClassName
import me.snoty.backend.wiring.node.registry.NodeRegistryInternal
import me.snoty.extension.ExtensionContributor
import me.snoty.extension.config.ConfigException
import me.snoty.extension.config.ConfigWrapper
import me.snoty.extension.injection.getFromAllScopes
import me.snoty.node.NodeHandler
import me.snoty.node.NodeHandlerContributor
import me.snoty.node.SkipRegisterIfMissing
import me.snoty.node.metadata.NodeMetadata
import me.snoty.node.metadata.metadataJson
import org.koin.core.Koin
import org.koin.core.annotation.Single
import org.koin.core.error.InstanceCreationException
import org.koin.core.error.NoDefinitionFoundException
import org.koin.core.parameter.parametersOf
import org.koin.core.scope.Scope
import org.koin.dsl.module
import kotlin.reflect.full.findAnnotation
import kotlin.reflect.full.hasAnnotation
import kotlin.reflect.jvm.jvmErasure

@Single
class NodeHandlerContributorLookup(private val koin: Koin) {
	val logger = KotlinLogging.logger {}

	val nodeRegistry: NodeRegistryInternal by koin.inject()

	data class NodeHandlerContributorData(
		val contributor: NodeHandlerContributor,
		val metadata: NodeMetadata,
		val scope: Scope,
	)

	fun loadAndRegisterNodeHandlers() {
		val extensions = koin.getFromAllScopes<ExtensionContributor>()
		logger.debug { "Collecting node handlers from ${extensions.size} extensions." }
		val nodeHandlerContributors = extensions.flatMap(::loadKoinModules)
		logger.debug { "Loaded ${nodeHandlerContributors.size} node handlers." }

		logger.debug { "Registering node handlers..." }
		val result = nodeHandlerContributors.map { (contributor, metadata, scope) ->
			registerNodeHandler(contributor, metadata, scope)
				.onFailure { ex ->
					val exception = prettify(ex)
					val isFatal = reportStartupFailure(contributor, metadata, exception)

					if (isFatal) throw exception
				}
		}
		val successCount = result.count { it.isSuccess }
		val allCount = result.size
		logger.info { "Successfully enabled $successCount / $allCount node handlers!" }
	}

	/**
	 * Stage 1: loading all Koin DI modules
	 */
	private fun loadKoinModules(extension: ExtensionContributor): List<NodeHandlerContributorData> =
		Koin().let { temporaryKoin ->
			temporaryKoin.loadModules(listOf(extension.koinModule))
			val nodeHandlerContributors: List<NodeHandlerContributor> = temporaryKoin.getAll<NodeHandlerContributor>()
			temporaryKoin.close()
			return@let nodeHandlerContributors
		}.map { contributor ->
			val metadata = metadataJson.decodeFromString<NodeMetadata>(contributor.metadata)
				.copy(settingsClass = contributor.settingsClass!!)

			val koinScope = contributor.koinScope
			val scope = koin.getOrCreateScope(koinScope.value, koinScope)

			logger.trace { "Loading modules for ${scope.scopeQualifier.value}..." }
			koin.loadModules(
				contributor.koinModules + module {
					scope(scope.scopeQualifier) {
						scoped { metadata }
						scoped { metadata.type }
					}
				},
			)

			NodeHandlerContributorData(contributor, metadata, scope)
		}

	/**
	 * Stage 2: creating the NodeHandler instances and registering them
	 * This will initialize non-eager services needed. Since all modules are registered, all Koin declarations should be available.
	 */
	private fun registerNodeHandler(
		contributor: NodeHandlerContributor,
		metadata: NodeMetadata,
		scope: Scope,
	) = runCatching {
		logger.trace { "Registering ${contributor.javaClass.simpleName}..." }

		val handler: NodeHandler = scope.get(
			clazz = contributor.nodeHandlerClass,
			parameters = { parametersOf(metadata, metadata.type) },
		)

		nodeRegistry.registerHandler(metadata, handler)

		logger.info { "Successfully enabled ${metadata.type.value} Node Handler!" }
	}

	private fun prettify(e: Throwable): Throwable = when (val cause = e.cause) {
		null -> e

		// unwrap recursively to the root cause
		else if e is InstanceCreationException -> prettify(cause)

		else -> e
	}

	private fun reportStartupFailure(contributor: NodeHandlerContributor, metadata: NodeMetadata, exception: Throwable?): Boolean {
		val nodeName = metadata.type
		val fatal = when (exception) {
			is ConfigException -> reportConfigExceptionStartupFailure(nodeName.value, exception)
			is NoDefinitionFoundException -> reportNoDefinitionFoundStartupFailure(nodeName.value, contributor, exception)
			else -> null
		}

		if (fatal != null) return fatal

		logger.error(exception) { "Failed to enable $nodeName" }
		return true
	}

	private fun reportConfigExceptionStartupFailure(nodeName: String, exception: ConfigException): Boolean? = when (val fail = exception.fail) {
		// the user hasn't configured it -> probably unwanted
		is ConfigFailure.MissingConfigValue -> {
			when {
				fail.type.simpleClassName == AdapterConfig::class.simpleName -> logger.info {
					"Didn't enable $nodeName because a required adapter is not configured $exception"
				}

				else -> logger.info {
					"Didn't enable $nodeName because the required config of type ${fail.type.simpleClassName} is missing"
				}
			}
			false
		}

		// the user hasn't configured a wrapper -> probably unwanted
		// wrappers only contain the actual wanted field and are simply used to allow sealed classes to work
		is ConfigFailure.DataClassFieldErrors if fail.type.jvmErasure.hasAnnotation<ConfigWrapper>() -> {
			logger.info {
				val wrapperName = fail.type.simpleClassName
				val fields = fail.errors.list.joinToString(", ") {
					(it as? ConfigFailure.MissingConfigValue)?.type?.simpleClassName ?: wrapperName
				}
				"Didn't enable $nodeName because the required config(s) of type(s) $fields is missing"
			}
			false
		}

		// couldn't handle the issue, fallthrough
		else -> null
	}

	private fun reportNoDefinitionFoundStartupFailure(
		nodeName: String,
		contributor: NodeHandlerContributor,
		exception: NoDefinitionFoundException,
	): Boolean {
		val skipAnnotation = contributor.nodeHandlerClass.findAnnotation<SkipRegisterIfMissing>()

		val missing = exception.message?.substringAfter("'")?.substringBefore("'")

		val missingIsSkipped = skipAnnotation?.value?.any { it.qualifiedName == missing } ?: false
		if (missingIsSkipped) {
			logger.info {
				"Didn't enable $nodeName because the dependency $missing is missing"
			}
			return false
		}

		logger.error(exception) { "Failed to enable $nodeName because dependency '$missing' is missing" }
		return true
	}
}
