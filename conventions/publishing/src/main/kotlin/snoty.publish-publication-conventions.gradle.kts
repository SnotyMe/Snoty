plugins {
	kotlin("jvm")
	id("snoty.publish-conventions")
}

java {
	withSourcesJar()
}

publishing.publications.create<MavenPublication>(name.replace("-", "")) {
	from(components["java"])
}
