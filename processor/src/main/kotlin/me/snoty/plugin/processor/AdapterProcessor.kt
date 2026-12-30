package me.snoty.plugin.processor

import com.google.devtools.ksp.closestClassDeclaration
import com.google.devtools.ksp.getAllSuperTypes
import com.google.devtools.ksp.processing.CodeGenerator
import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.processing.SymbolProcessorEnvironment
import com.google.devtools.ksp.processing.SymbolProcessorProvider
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSFile
import com.google.devtools.ksp.symbol.KSNode
import com.google.devtools.ksp.visitor.KSTopDownVisitor
import com.squareup.kotlinpoet.ksp.toClassName
import me.snoty.plugin.utils.SpiContributor
import me.snoty.plugin.utils.writeSpiFile

class AdapterProcessor(
	private val logger: KSPLogger,
	private val codeGenerator: CodeGenerator,
) : SymbolProcessor, KSTopDownVisitor<KSFile, Unit>(enableNewFeatures = true) {
	override fun process(resolver: Resolver): List<KSAnnotated> {
		resolver.getNewFiles()
			.forEach { it.accept(this, it) }

		return emptyList()
	}

	override fun visitClassDeclaration(classDeclaration: KSClassDeclaration, data: KSFile) {
		// logger.warn(classDeclaration.getAllSuperTypes().toList().toString())
		val adapter = classDeclaration.getAllSuperTypes()
			.singleOrNull {
				it.declaration
					.closestClassDeclaration()
					?.superTypes
					?.any { superType ->
						superType.resolve().declaration.qualifiedName?.asString() == "me.snoty.backend.adapter.Adapter"
					} == true
			} ?: return

		logger.info(
			"Found adapter: ${classDeclaration.simpleName.asString()} is impl for ${adapter.toClassName().simpleName}",
			data,
		)

		codeGenerator.writeSpiFile(
			adapter.toClassName().canonicalName,
			listOf(SpiContributor(classDeclaration.toClassName(), data)),
		)
	}

	override fun defaultHandler(node: KSNode, data: KSFile) = Unit

	class Provider : SymbolProcessorProvider {
		override fun create(environment: SymbolProcessorEnvironment): SymbolProcessor =
			AdapterProcessor(environment.logger, environment.codeGenerator)
	}
}
