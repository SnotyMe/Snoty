plugins {
	`maven-publish`
}

publishing {
	// applies to every publication, including ones other plugins create later (e.g. `pluginMaven` + plugin markers)
	publications.withType<MavenPublication>().configureEach {
		pom {
			scm {
				url = "scm:git:https://github.com/SnotyMe/Snoty"
			}
		}
	}
}
