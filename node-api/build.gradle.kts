plugins {
	id("snoty.extension-conventions")
	id("snoty.publish-publication-conventions")
	id("snoty.publish-repo-conventions")
}

group = "me.snoty.extension"

dependencies {
	api(projects.extensionApi)
}
