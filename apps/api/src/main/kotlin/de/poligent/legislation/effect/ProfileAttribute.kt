package de.poligent.legislation.effect

import de.poligent.legislation.CompanySize
import de.poligent.legislation.DependsOn
import de.poligent.legislation.Profile
import kotlin.reflect.KClass
import kotlin.reflect.KParameter
import kotlin.reflect.KType
import kotlin.reflect.full.findAnnotation
import kotlin.reflect.full.isSubclassOf
import kotlin.reflect.full.primaryConstructor

/** One kind of fact a Profile can hold, as in the `profile_attributes` table. */
data class ProfileAttribute(
    val name: String,
    val category: AttributeCategory,
    val type: AttributeType,
    /** The name of the attribute that needs a value before this one makes sense. */
    val dependsOn: String? = null,
    /** The allowed values of an ENUM or ENUM_SET. Not in the table. */
    val values: List<String> = emptyList(),
)

/** The nested classes of [Profile]. The Profile form groups its fields by them. */
enum class AttributeCategory { BASE, WORK, EDUCATION, FAMILY }

enum class AttributeType(val operators: Set<Operator>) {
    ENUM(setOf(Operator.EQ, Operator.NEQ)),
    ENUM_SET(setOf(Operator.CONTAINS, Operator.NOT_CONTAINS)),
    BOOLEAN(setOf(Operator.EQ, Operator.NEQ)),
    NUMBER(
        setOf(
            Operator.EQ,
            Operator.NEQ,
            Operator.GT,
            Operator.GTE,
            Operator.LT,
            Operator.LTE,
        ),
    ),
}

enum class Operator { EQ, NEQ, CONTAINS, NOT_CONTAINS, GT, GTE, LT, LTE }

/** The Profile attributes: [Profile] flattened, in its order. */
internal val profileAttributes: List<ProfileAttribute> = properties(Profile::class)
    .flatMap { category ->
        properties(category.type.kClass).map { property ->
            ProfileAttribute(
                name = snakeCase(property.name!!),
                category = AttributeCategory.valueOf(category.name!!.uppercase()),
                type = attributeType(property.type),
                dependsOn = property.findAnnotation<DependsOn>()?.attribute,
                values = allowedValues(property.type),
            )
        }
    }

internal const val BIRTH_YEAR = "birth_year"

/**
 * Not a Profile attribute: matching derives the age from [BIRTH_YEAR] on the day it runs. Criteria
 * can use it like one.
 */
internal const val AGE = "age"

/** What a Criterion can check: every Profile attribute, and the age. */
internal val criterionAttributes: List<ProfileAttribute> =
    profileAttributes + profileAttributes.single { it.name == BIRTH_YEAR }.copy(name = AGE)

/**
 * Changes when a name, a type, a dependency or an allowed value does. Each Effect keeps it, so a
 * change of the attributes can be told from one of the prompt.
 */
internal val attributesVersion: String = versionOf(
    criterionAttributes.sortedBy { it.name }.joinToString("\n") {
        "${it.name} ${it.type} ${it.dependsOn} ${it.values.sorted()}"
    },
)

/** The constructor's parameters: unlike a class's properties, they keep their order. */
private fun properties(type: KClass<*>): List<KParameter> = type.primaryConstructor!!.parameters

private val KType.kClass get() = classifier as KClass<*>

private fun attributeType(type: KType) = when {
    type.kClass == Set::class -> AttributeType.ENUM_SET
    type.kClass == Boolean::class -> AttributeType.BOOLEAN
    type.kClass == Int::class || type.kClass == CompanySize::class -> AttributeType.NUMBER
    type.kClass.isSubclassOf(Enum::class) -> AttributeType.ENUM
    else -> error("No attribute type for $type")
}

private fun allowedValues(type: KType): List<String> {
    val valueType = if (type.kClass == Set::class) type.arguments.single().type!! else type
    return valueType.kClass.java.enumConstants.orEmpty().map { (it as Enum<*>).name }
}

private fun snakeCase(name: String) = name.replace(Regex("[A-Z]")) { "_${it.value.lowercase()}" }
