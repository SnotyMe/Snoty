package me.snoty.extension.data

import kotlin.reflect.KClass

interface IntermediateDataMapperRegistry {
    operator fun <T : IntermediateData> get(clazz: KClass<out T>): IntermediateDataMapper<T>

    fun getFirstCompatibleMapper(clazz: KClass<*>): IntermediateDataMapper<out IntermediateData>

    fun getAll(): List<IntermediateDataMapper<*>>
}
