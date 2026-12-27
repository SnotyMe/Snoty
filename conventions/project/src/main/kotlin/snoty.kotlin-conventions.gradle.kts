plugins {
	kotlin("jvm")
	id("org.jetbrains.kotlinx.kover")
}

kover {
	merge {
		allProjects()
	}
	currentProject {
		sources {
			includedSourceSets.add(sourceSets.main.name)
		}
	}
}
