package me.snoty.backend.utils.bson

import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.encoding.CompositeDecoder
import org.bson.Document

/**
 * Tries recursively replacing values with coerced versions that align with the serial descriptor expectation
 */
fun Document.coerceTo(descriptor: SerialDescriptor): Document =
	coerceValue(this, descriptor) as Document

@Suppress("CyclomaticComplexMethod") // false positive due to 3 gazillion branches
fun coerceValue(value: Any?, descriptor: SerialDescriptor): Any? {
	if (value == null) return null
	if (descriptor.isInline) return coerceValue(value, descriptor.getElementDescriptor(0))

	return when (descriptor.kind) {
		PrimitiveKind.BOOLEAN -> when (value) {
			is String -> value.trim().lowercase().toBooleanStrictOrNull() ?: value
			else -> value
		}

		PrimitiveKind.BYTE, PrimitiveKind.SHORT, PrimitiveKind.INT -> when (value) {
			is String -> value.trim().toIntOrNull() ?: value
			is Long -> if (value in Int.MIN_VALUE..Int.MAX_VALUE) value.toInt() else value
			else -> value
		}

		PrimitiveKind.LONG -> when (value) {
			is String -> value.trim().toLongOrNull() ?: value
			is Int -> value.toLong()
			else -> value
		}

		PrimitiveKind.FLOAT, PrimitiveKind.DOUBLE -> when (value) {
			is String -> value.trim().toDoubleOrNull() ?: value
			is Int -> value.toDouble()
			is Long -> value.toDouble()
			else -> value
		}

		PrimitiveKind.STRING -> when (value) {
			is Number, is Boolean -> value.toString()
			else -> value
		}

		StructureKind.CLASS, StructureKind.OBJECT -> when (value) {
			is Map<*, *> -> Document().also { result ->
				value.forEach { [key, v] ->
					val index = descriptor.getElementIndex(key.toString())
					result[key.toString()] =
						if (index == CompositeDecoder.UNKNOWN_NAME) v
						else coerceValue(v, descriptor.getElementDescriptor(index))
				}
			}

			else -> value
		}

		StructureKind.LIST -> when (value) {
			is Collection<*> -> value.map { coerceValue(it, descriptor.getElementDescriptor(0)) }
			else -> value
		}

		StructureKind.MAP -> when (value) {
			is Map<*, *> -> Document().also { result ->
				val valueDescriptor = descriptor.getElementDescriptor(1)
				value.forEach { [key, v] ->
					result[key.toString()] = coerceValue(v, valueDescriptor)
				}
			}

			else -> value
		}

		// contextual / polymorphic / enum / custom: leave as-is
		else -> value
	}
}
