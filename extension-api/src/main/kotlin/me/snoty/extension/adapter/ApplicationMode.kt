package me.snoty.extension.adapter

enum class ApplicationMode(
    val withFrontend: Boolean,
) {
    FULLSTACK(
        withFrontend = true,
    ),
    BACKEND(
        withFrontend = false,
    ),
}
