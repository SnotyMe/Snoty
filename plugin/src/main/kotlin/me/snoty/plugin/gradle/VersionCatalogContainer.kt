package me.snoty.plugin.gradle

import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.getByType
import kotlin.jvm.optionals.getOrNull

class VersionCatalogContainer(
	val project: Project,
	catalogsExt: VersionCatalogsExtension,
) {
	val snotyCatalog =
		catalogsExt.find("snotyLibs").getOrNull()
			?: catalogsExt.find("libs").getOrNull()
			?: error("Neither version catalog 'snotyLibs' nor 'libs' found.")
	val catalogs = listOfNotNull(
		snotyCatalog,
		catalogsExt.find("ktorLibs").getOrNull(),
	)

	fun getLibrary(vararg names: String) = names.firstNotNullOfOrNull { alias ->
		catalogs.firstNotNullOfOrNull { it.findLibrary(alias).getOrNull()?.orNull }
	} ?: error("Library ${names.joinToString(" or ", prefix = "'", postfix = "'")} not found in version catalogs ${catalogs.joinToString { it.name }}")

	val snotyVersion by lazy {
		snotyCatalog.findVersion("snoty").getOrNull()?.requiredVersion
			?: error("Version 'snoty' not found in version catalog")
	}
}

fun createVersionCatalogContainer(target: Project): VersionCatalogContainer? {
	val catalogs = target.rootProject.extensions.getByType<VersionCatalogsExtension>()
	if (catalogs.catalogNames.isEmpty()) {
		// accessor generation never evaluates the project, so this only fails real builds
		target.afterEvaluate { error("No version catalog found") }
		return null
	}

	return VersionCatalogContainer(target, catalogs)
}
