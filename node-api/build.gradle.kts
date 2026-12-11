plugins {
	alias(libs.plugins.kotlin.serialization)
	id("snoty.extension-conventions")
	id("snoty.publish-conventions")
	id("snoty.publish-repo-conventions")
}

dependencies {
	api(projects.extensionApi)
}
