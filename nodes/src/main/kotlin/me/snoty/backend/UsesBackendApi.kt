package me.snoty.backend

/**
 * Annotate a File with this Annotation to permit usage of the Backend API
 * Otherwise, only the Extension API is permitted
 *
 * This is done to prevent accidentally things that should be stabilized in the Extension API
 * because it is overlooked that the import is from the Backend API.
 */
@Target(AnnotationTarget.FILE)
annotation class UsesBackendApi
