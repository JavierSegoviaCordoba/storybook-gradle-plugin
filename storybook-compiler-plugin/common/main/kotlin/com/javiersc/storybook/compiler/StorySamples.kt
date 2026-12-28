package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.descriptors.ClassKind
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.declarations.DirectDeclarationsAccess
import org.jetbrains.kotlin.fir.declarations.FirConstructor
import org.jetbrains.kotlin.fir.declarations.collectEnumEntries
import org.jetbrains.kotlin.fir.declarations.getSealedClassInheritors
import org.jetbrains.kotlin.fir.declarations.utils.isEnumClass
import org.jetbrains.kotlin.fir.declarations.utils.isSealed
import org.jetbrains.kotlin.fir.resolve.providers.symbolProvider
import org.jetbrains.kotlin.fir.resolve.toRegularClassSymbol
import org.jetbrains.kotlin.fir.symbols.impl.FirRegularClassSymbol
import org.jetbrains.kotlin.fir.types.ConeKotlinType
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.fir.types.coneType
import org.jetbrains.kotlin.fir.types.isExtensionFunctionType
import org.jetbrains.kotlin.fir.types.isMarkedNullable
import org.jetbrains.kotlin.fir.types.type

internal const val COMPOSABLE = "androidx.compose.runtime.internal.ComposableFunction"

internal val ConeKotlinType.fqName: String
    get() = classId?.asSingleFqName()?.asString().orEmpty()

/** The Kotlin of a value of each type, for what has no control. */
internal class StorySamples(private val session: FirSession) {

    fun isFunction(type: ConeKotlinType): Boolean =
        type.fqName.startsWith("kotlin.Function") || type.fqName.startsWith(COMPOSABLE)

    fun returns(type: ConeKotlinType): ConeKotlinType? = type.typeArguments.lastOrNull()?.type

    fun returnsUnit(type: ConeKotlinType): Boolean = returns(type)?.fqName == "kotlin.Unit"

    /** How many parameters a lambda of this type declares, without its receiver. */
    fun arguments(type: ConeKotlinType): Int =
        type.typeArguments.size - if (type.isExtensionFunctionType(session)) 2 else 1

    fun lambda(type: ConeKotlinType, body: String): String {
        val count: Int = arguments(type)
        val ignored: String = if (count > 1) List(count) { "_" }.joinToString() + " -> " else ""
        return "{ $ignored$body }"
    }

    fun of(type: ConeKotlinType, name: String): String? =
        when {
            isFunction(type) && returnsUnit(type) ->
                lambda(type, if (type.fqName.startsWith(COMPOSABLE)) "Slot(\"$name\")" else "")
            isFunction(type) -> returns(type)?.let { of(it, name) }?.let { lambda(type, it) }
            type.isMarkedNullable -> "null"
            else -> plain(type, name)
        }

    /** The sample of a picture, also when it may be absent. */
    fun picture(type: ConeKotlinType): String? = plain(type, "")

    private fun plain(type: ConeKotlinType, name: String): String? =
        when (type.fqName) {
            "kotlin.String" -> "\"$name\""
            "kotlin.Boolean" -> "false"
            "kotlin.Int" -> "0"
            "kotlin.Float" -> "0f"
            "kotlin.Double" -> "0.0"
            "androidx.compose.ui.graphics.vector.ImageVector" -> "sampleIcon"
            "androidx.compose.ui.graphics.painter.Painter" -> "samplePicture"
            else -> type.toRegularClassSymbol(session)?.let(::of)
        }

    private fun of(symbol: FirRegularClassSymbol): String? {
        val name: String = symbol.classId.asSingleFqName().asString()
        return when {
            symbol.isEnumClass ->
                symbol.fir.collectEnumEntries(session).firstOrNull()?.let { "$name.${it.name}" }
            symbol.isSealed -> sealed(symbol).values.firstOrNull()
            symbol.classKind == ClassKind.OBJECT -> name
            else -> null
        }
    }

    /** Each case of a sealed type that can be written, with its Kotlin. */
    fun sealed(symbol: FirRegularClassSymbol): Map<String, String> =
        symbol.fir
            .getSealedClassInheritors(session)
            .mapNotNull { id ->
                val case = session.symbolProvider.getClassLikeSymbolByClassId(id)
                (case as? FirRegularClassSymbol)?.let { value ->
                    construct(value)?.let { id.shortClassName.asString() to it }
                }
            }
            .toMap()

    @OptIn(DirectDeclarationsAccess::class)
    private fun construct(symbol: FirRegularClassSymbol): String? {
        val name: String = symbol.classId.asSingleFqName().asString()
        if (symbol.classKind == ClassKind.OBJECT) return name
        val constructor: FirConstructor? =
            symbol.fir.declarations.filterIsInstance<FirConstructor>().firstOrNull()
        val arguments: List<String?> =
            constructor
                ?.valueParameters
                .orEmpty()
                .filter { it.defaultValue == null }
                .map { parameter ->
                    val parameterName: String = parameter.name.asString()
                    of(parameter.returnTypeRef.coneType, parameterName)?.let {
                        "$parameterName = $it"
                    }
                }
        return if (constructor == null || null in arguments) null
        else "$name(${arguments.joinToString()})"
    }
}
