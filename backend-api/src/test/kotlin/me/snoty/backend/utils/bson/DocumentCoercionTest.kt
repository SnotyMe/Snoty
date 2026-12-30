package me.snoty.backend.utils.bson

import kotlinx.serialization.Serializable
import kotlinx.serialization.serializer
import me.snoty.backend.test.TestCodecRegistry
import me.snoty.utils.bson.decode
import org.bson.Document
import org.junit.jupiter.api.Test
import kotlin.reflect.full.declaredMemberProperties
import kotlin.test.assertEquals
import kotlin.time.Clock

class DocumentCoercionTest {
	@Serializable
	data class AllTypes(
		val boolean: Boolean?,
		val byte: Byte?,
		val short: Short?,
		val int: Int?,
		val long: Long?,
		val float: Float?,
		val double: Double?,
		val string: String?,
		val nested: AllTypes?,
		val list: List<AllTypes>?,
		val map: Map<String, AllTypes>?,
	)

	@Test
	fun `coerces string inputs to target types`() {
		val allPrimitives = Document(
			mapOf(
				"boolean" to "true",
				"byte" to "0",
				"short" to "1",
				"int" to "2",
				"long" to "3",
				"float" to "4.4",
				"double" to "5.5",
				"string" to "6",
			),
		)
		val input = Document(allPrimitives)
		input["nested"] = allPrimitives
		input["list"] = listOf(allPrimitives)
		input["map"] = mapOf("key" to allPrimitives)

		val coerced = input.coerceTo(serializer<AllTypes>().descriptor)
		val decoded = TestCodecRegistry.decode(AllTypes::class, coerced)

		val allPrimitivesObject = AllTypes(
			true,
			0,
			1,
			2,
			3,
			4.4f,
			5.5,
			"6",
			nested = null,
			list = null,
			map = null,
		)
		val output = allPrimitivesObject.copy(
			nested = allPrimitivesObject,
			list = listOf(allPrimitivesObject),
			map = mapOf("key" to allPrimitivesObject),
		)

		assertEquals(
			output,
			decoded,
		)
	}

	@Test
	fun `overcoerces resulting in serialization error down the line`() {
		val allPrimitives: Map<String, List<Pair<String, Any?>>> = mapOf(
			"byte" to listOf(
				"1.5" to "1.5",
				Short.MAX_VALUE.toString() to Short.MAX_VALUE.toInt(),
			),
			"short" to listOf(
				"1.5" to "1.5",
				Int.MAX_VALUE.toString() to Int.MAX_VALUE,
			),
			"int" to listOf(
				"1.5" to "1.5",
				Long.MAX_VALUE.toString() to Long.MAX_VALUE.toString(),
			),
			"long" to listOf(
				"1.5" to "1.5",
				Long.MAX_VALUE.toString() + "0" to Long.MAX_VALUE.toString() + "0",
			),
		)

		allPrimitives.flatMap { [key, values] ->
			values.map { key to it }
		}.forEach { [key, values] ->
			val [inputValue, outputValue] = values
			val input = Document(key, inputValue)
			val expectedOutput = Document(key, outputValue)
			assertEquals(expectedOutput, input.coerceTo(serializer<AllTypes>().descriptor))
		}
	}

	@Test
	fun `leaves uncoercable values alone`() {
		val tests = listOf("nö", Document("key", "value"), Document("key", Clock.System.now()))

		AllTypes::class.declaredMemberProperties
			.forEach { property ->
				tests.forEach { testValue ->
					val input = Document(property.name, testValue)
					assertEquals(input, input.coerceTo(serializer<AllTypes>().descriptor))
				}
			}
	}
}
