package me.snoty.plugin.utils

import com.google.devtools.ksp.KspExperimental
import com.google.devtools.ksp.getDeclaredProperties
import com.google.devtools.ksp.getJavaClassByName
import com.google.devtools.ksp.getKotlinClassByName
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration
import com.google.devtools.ksp.symbol.KSPropertyDeclaration
import com.google.devtools.ksp.symbol.KSType
import com.google.devtools.ksp.symbol.KSTypeAlias
import com.google.devtools.ksp.symbol.KSTypeReference
import com.google.devtools.ksp.symbol.Modifier
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.asClassName
import com.squareup.kotlinpoet.ksp.toClassName
import com.squareup.kotlinpoet.ksp.toClassNameOrNull
import com.squareup.kotlinpoet.ksp.toTypeName
import kotlinx.serialization.SerialName
import kotlinx.serialization.Transient
import me.snoty.extension.credential.CredentialRef
import me.snoty.extension.credential.RegisterCredential
import me.snoty.extension.schema.DisplayName
import me.snoty.extension.schema.DurationLimits
import me.snoty.extension.schema.EmptySchema
import me.snoty.extension.schema.FieldCensored
import me.snoty.extension.schema.FieldDefaultValue
import me.snoty.extension.schema.FieldDescription
import me.snoty.extension.schema.FieldHidden
import me.snoty.extension.schema.FieldName
import me.snoty.extension.schema.Language
import me.snoty.extension.schema.Multiline
import me.snoty.extension.schema.NoSchema
import me.snoty.extension.schema.NumberRange
import me.snoty.extension.schema.ObjectSchema
import me.snoty.extension.schema.SchemaField
import me.snoty.extension.schema.SchemaFieldDetails
import me.snoty.utils.toTitleCase
import kotlin.reflect.KClass
import kotlin.time.Duration

@OptIn(KspExperimental::class)
fun generateObjectSchema(
	resolver: Resolver,
	clazz: KSClassDeclaration,
	visited: List<ClassName> = emptyList(),
): ObjectSchema? {
	when (clazz.toClassName()) {
		NoSchema::class.asClassName() -> return null
		EmptySchema::class.asClassName() -> return emptyList()
	}

	@Suppress("detekt:PropertyWrapping", "detekt:Wrapping", "detekt:FunctionLiteral") // prevent indentation hell
	val objectSchema = clazz.getDeclaredProperties().filterNot { it.hasAnnotation<Transient>() || !it.hasBackingField }.map { prop ->
		val name = prop.simpleName
		val hidden = prop.hasAnnotation<FieldHidden>()
		val censored = prop.hasAnnotation<FieldCensored>()
		val displayName = prop.getAnnotation<FieldName>()?.value ?: name.asString().toTitleCase()
		val description = prop.getAnnotation<FieldDescription>()?.value
		val defaultValue = prop.getAnnotation<FieldDefaultValue>()?.value

		val details = resolver.getDetails(prop, visited)
		val type = details?.let {
			resolver.getKotlinClassByName(details::class.qualifiedName!!)?.getAnnotation<SerialName>()?.value
		} ?: prop.type.unwrapValueClasses().toString()
		SchemaField(
			name = name.asString(),
			type = type,
			defaultValue = defaultValue,
			displayName = displayName,
			description = description,
			hidden = hidden,
			censored = censored,
			details = details,
		)
	}.toMutableList()

	when (clazz.superTypes.count { it.resolve().declaration.modifiers.contains(Modifier.SEALED) }) {
		0 -> {}

		1 -> {
			val constant = clazz.getAnnotation<SerialName>()?.value ?: clazz.simpleName.asString()
			objectSchema += SchemaField(
				name = "type",
				type = "Enum",
				displayName = "Type",
				defaultValue = constant,
				description = "The discriminator type of the object",
				details = SchemaFieldDetails.EnumDetails(
					values = listOf(
						SchemaFieldDetails.EnumDetails.EnumConstant(
							displayName = constant,
							value = constant,
						),
					),
				),
				hidden = true,
				censored = false,
			)
		}

		else -> error("Cannot generate schema for class with more than one sealed supertype")
	}

	return objectSchema
}

@OptIn(KspExperimental::class)
@Suppress("detekt:CyclomaticComplexMethod", "detekt:LongMethod") // this method is a catastrophe - will be refactored at some point
fun Resolver.getDetails(
	prop: KSPropertyDeclaration,
	visited: List<ClassName>,
	rawType: KSType = prop.type.resolve(),
	annotated: KSAnnotated = prop,
): SchemaFieldDetails? {
	// typealiases resolve to a KSType whose declaration is the alias itself (with the alias' own, usually empty, type arguments)
	val type = rawType.expandTypeAliases()
	val propertyFqdn = "${prop.parentDeclaration?.qualifiedName?.asString()}#${prop.simpleName.asString()}"

	// work around `KSType#toClassName` throwing an exception when the type has type parameters
	val className = type.toClassNameOrNull() ?: (type.declaration as KSClassDeclaration).toClassName()
	val valueClassProperty = type.valueClassProperty()
	return when {
		Collection::class.isAssignableFrom(type, this) -> {
			val typeRef = type.arguments.single().type!!
			val genericType = typeRef.resolve()
			// get the details of the generic type
			// e.g. `List<@Language("json") String>`
			val fieldDetails = getDetails(prop, visited, genericType, typeRef)
			// wrap into CollectionDetails to potentially add collection metadata later
			SchemaFieldDetails.CollectionDetails(fieldDetails)
		}

		Enum::class.isAssignableFrom(type, this) ->
			getEnumDetails(type)

		String::class.isAssignableFrom(type, this) ->
			SchemaFieldDetails.PlaintextDetails(
				lines = annotated.getAnnotation<Multiline>()?.values ?: Multiline.DEFAULT_LINES,
				language = annotated.getAnnotation<Language>()?.value,
			)

		Map::class.isAssignableFrom(type, this) -> {
			val keyType = type.arguments[0].type!!
			val valueType = type.arguments[1].type!!

			val keyDetails = getDetails(prop, visited, keyType.resolve(), keyType)
			val valueDetails = getDetails(prop, visited, valueType.resolve(), valueType)

			SchemaFieldDetails.MapDetails(keyDetails, valueDetails)
		}

		CredentialRef::class.isAssignableFrom(type, this) -> {
			// literal crime right here, wait for the refactor
			@Suppress("detekt:Wrapping", "detekt:BinaryExpressionWrapping", "detekt:ArgumentListWrapping")
			val credentialType = (((prop.type
				.element ?: error("Cannot resolve element of type ${prop.type}"))
				.typeArguments.singleOrNull() ?: error("Expected single type parameter for CredentialRef, got ${prop.type.element?.typeArguments?.size ?: 0}"))
				.type ?: error("Cannot resolve type parameter of CredentialRef in property $propertyFqdn"))
			val credentialClass = getJavaClassByName(credentialType.resolve().toClassName().canonicalName)
				?: error("${credentialType.toTypeName()} is not a valid class")
			val registerCredential = credentialClass.getAnnotation<RegisterCredential>()
				?: error(
					"Missing @${RegisterCredential::class.simpleName} on credential type ${credentialType.toTypeName()} used in property $propertyFqdn",
				)

			SchemaFieldDetails.CredentialDetails(
				credentialType = registerCredential.type,
				schema = generateObjectSchema(resolver = this, clazz = credentialClass, visited = visited + className)!!,
			)
		}

		Duration::class.isAssignableFrom(type, this) -> {
			val limits = annotated.getAnnotation<DurationLimits>()

			SchemaFieldDetails.DurationDetails(
				min = limits?.min?.let(Duration::parse),
				max = limits?.max?.let(Duration::parse),
			)
		}

		// value classes are serialized as their single underlying value,
		// so the field is described as if it had the underlying type directly
		valueClassProperty != null -> getDetails(prop, visited, valueClassProperty.type.resolve(), annotated)

		Number::class.isAssignableFrom(type, this) -> getNumberDetails(type, annotated)

		Any::class.isAssignableFrom(type, this)
			&& !className.packageName.startsWith("java")
			&& !className.packageName.startsWith("kotlin")
		-> {
			val classDeclaration = type.declaration as KSClassDeclaration
			val isSealed = classDeclaration.modifiers.contains(Modifier.SEALED)

			when {
				visited.contains(className) ->
					// probably a recursive reference of a sealed class in a subclass of that sealed class (see ReshapeField)
					if (isSealed || getKotlinClassByName(visited.last().canonicalName)?.modifiers?.contains(Modifier.SEALED) == true) null
					else throw IllegalStateException("Circular reference detected: $visited")

				isSealed -> SchemaFieldDetails.SealedObjectDetails(
					className = className.canonicalName,
					schemas = classDeclaration.getSealedSubclasses()
						.map {
							val serialName = it.getAnnotation<SerialName>()?.value ?: it.simpleName.asString()
							SchemaFieldDetails.SealedObjectDetails.SealedSubtypeDetails(
								serialName = serialName,
								displayName = it.getAnnotation<FieldName>()?.value ?: serialName,
								schema = generateObjectSchema(resolver = this, clazz = it, visited = visited + className)!!,
							)
						}
						.toList(),
				)

				else -> SchemaFieldDetails.ObjectDetails(
					className = className.canonicalName,
					schema = generateObjectSchema(
						resolver = this,
						clazz = getKotlinClassByName(className.canonicalName)!!,
						visited = visited + className,
					)!!,
				)
			}
		}

		else -> null
	}
}

/**
 * Resolves (nested) typealiases to their underlying type
 */
private tailrec fun KSType.expandTypeAliases(): KSType {
	val alias = declaration as? KSTypeAlias ?: return this
	val expanded = alias.type.resolve()
	return (if (isMarkedNullable) expanded.makeNullable() else expanded).expandTypeAliases()
}

/**
 * Returns the single underlying property if this type is a value class.
 * Value classes from the standard library (e.g. [Duration], [UInt]) are excluded,
 * as they have their own (de)serialization and must not be unwrapped.
 */
@Suppress("detekt:ReturnCount")
private fun KSType.valueClassProperty(): KSPropertyDeclaration? {
	val clazz = declaration as? KSClassDeclaration ?: return null
	// compiled classes from other modules (e.g. `api`) only carry the `INLINE` modifier, not `VALUE` (for some god damn reason wtf)
	if (Modifier.VALUE !in clazz.modifiers && Modifier.INLINE !in clazz.modifiers) return null
	val packageName = clazz.packageName.asString()
	if (packageName.startsWith("kotlin") || packageName.startsWith("java")) return null

	val parameter = clazz.primaryConstructor?.parameters?.singleOrNull() ?: return null
	return clazz.getDeclaredProperties().firstOrNull { it.simpleName == parameter.name }
}

private fun KSTypeReference.unwrapValueClasses(): KSTypeReference =
	resolve().expandTypeAliases().valueClassProperty()?.type?.unwrapValueClasses() ?: this

@OptIn(KspExperimental::class)
private fun KClass<*>.isAssignableFrom(type: KSType, resolver: Resolver): Boolean =
	resolver
		.getKotlinClassByName(qualifiedName!!)!!
		.asStarProjectedType()
		.isAssignableFrom(type.makeNotNullable())

private fun getEnumDetails(type: KSType): SchemaFieldDetails.EnumDetails {
	val elements = (type.declaration as KSClassDeclaration).declarations
		.filterIsInstance<KSClassDeclaration>()
		.filter { !it.isCompanionObject }
		.map {
			val value = it.getAnnotation<SerialName>()?.value ?: it.simpleName.asString()
			val displayName = it.getAnnotation<DisplayName>()?.value
			SchemaFieldDetails.EnumDetails.EnumConstant(value, displayName ?: value.toTitleCase())
		}
		.toList()
	return SchemaFieldDetails.EnumDetails(elements)
}

private fun getNumberDetails(type: KSType, annotated: KSAnnotated): SchemaFieldDetails.NumberDetails {
	val defaultAnnotation = NumberRange()
	val limits = annotated.getAnnotation<NumberRange>()

	val floating = when (type.toClassName().canonicalName) {
		Byte::class.qualifiedName, Short::class.qualifiedName, Int::class.qualifiedName, Long::class.qualifiedName -> false
		Float::class.qualifiedName, Double::class.qualifiedName -> true
		else -> error("Unsupported number type: ${type.toClassName().canonicalName}")
	}

	return SchemaFieldDetails.NumberDetails(
		floating = floating,
		min = limits?.min.takeIf { it != defaultAnnotation.min },
		max = limits?.max.takeIf { it != defaultAnnotation.max },
	)
}
