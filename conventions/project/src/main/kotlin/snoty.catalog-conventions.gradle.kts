plugins {
	`version-catalog`
	`maven-publish`
}

catalog {
	versionCatalog {
		val snotyVersion = version("snoty", rootProject.version.toString())

		library("nodeApi", "me.snoty.extension", "node-api").versionRef(snotyVersion)
		library("extensionApi", "me.snoty.extension", "extension-api").versionRef(snotyVersion)
		library("backendApi", "me.snoty.backend", "backend-api").versionRef(snotyVersion)

		library("plugin", "me.snoty.extension", "plugin").versionRef(snotyVersion)
		plugin("snoty", "me.snoty.plugin").versionRef(snotyVersion)

		versionCatalogs.forEach { catalog ->
			// map of version - alias | needed to guess the aliases used
			val versions = catalog.versionAliases.associate { alias ->
				val version = catalog.findVersion(alias)
				version.get().displayName to alias.replace(".", "-")
			}

			catalog.versionAliases.forEach { alias ->
				version(alias, catalog.findVersion(alias).get().displayName)
			}

			catalog.libraryAliases.forEach { alias ->
				val lib = catalog.findLibrary(alias).get().get()
				val fullAlias = when {
					lib.group.startsWith("io.ktor") -> "ktor-$alias"
					else -> alias
				}
				library(fullAlias, lib.group, lib.name)
					.let {
						val libVersion = lib.version!!
						when (val version = versions[libVersion]) {
							null -> it.version(libVersion)
							else -> it.versionRef(version)
						}
					}
			}
		}
	}
}

publishing {
	publications {
		create<MavenPublication>("versionCatalog") {
			from(components["versionCatalog"])
			pom {
				scm {
					url = "scm:git:https://github.com/SnotyMe/Snoty"
				}
			}
			artifactId = "versions"
		}
	}
}
