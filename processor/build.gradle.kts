plugins {
	id("snoty.publish-publication-conventions")
	id("snoty.publish-repo-conventions")
}

group = "me.snoty.extension"

kotlin {
	compilerOptions {
		optIn.addAll(
			"com.squareup.kotlinpoet.DelicateKotlinPoetApi",
		)
	}
}

dependencies { with(libs) {
	implementation(projects.extensionApi)
	implementation(ksp.api)
	implementation(libs.koin.annotations)
	implementation("org.jetbrains.kotlin:kotlin-reflect:${libs.versions.kotlin.get()}")
	val kotlinpoet = "2.2.0"
	implementation("com.squareup:kotlinpoet-jvm:$kotlinpoet")
	implementation("com.squareup:kotlinpoet-ksp:$kotlinpoet")
	implementation("com.squareup:kotlinpoet-metadata:$kotlinpoet")
}}
