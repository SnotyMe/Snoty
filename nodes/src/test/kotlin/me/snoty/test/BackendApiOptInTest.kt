package me.snoty.test

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.architecture.KoArchitectureCreator.assertArchitecture
import com.lemonappdev.konsist.api.architecture.Layer
import com.lemonappdev.konsist.api.ext.provider.hasAnnotationOf
import me.snoty.backend.UsesBackendApi
import org.junit.jupiter.api.Test

class BackendApiOptInTest {
	@Test
	fun `only opted-in packages use backend api`() {
		(Konsist.scopeFromProduction(moduleName = "nodes") + Konsist.scopeFromProduction(moduleName = "api"))
			.slice { !it.hasAnnotationOf<UsesBackendApi>() }
			.assertArchitecture {
				val nodes = Layer("Nodes", "me.snoty.node..")
				val backendApi = Layer("BackendApi", "me.snoty.backend..")
				val utils = Layer("Utils", "me.snoty.utils..")

				nodes.doesNotDependOn(backendApi)
				nodes.dependsOn(utils)
			}
	}
}
