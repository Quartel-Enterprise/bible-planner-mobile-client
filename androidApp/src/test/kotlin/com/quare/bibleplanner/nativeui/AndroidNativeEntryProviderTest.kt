package com.quare.bibleplanner.nativeui

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.navigation.loadNativeEntryFactories
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRouteDestination
import com.quare.bibleplanner.core.model.route.NavRoute
import java.io.File
import kotlin.reflect.KClass
import kotlin.reflect.KType
import kotlin.reflect.full.primaryConstructor
import kotlin.reflect.jvm.isAccessible
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/*
 * Why: Android has no shared fallback, so a route whose android/feature module lacks a NativeEntryFactory
 * would only crash on a device. The factories come from the META-INF/services files of every module the app
 * depends on, as in the app.
 */
internal class AndroidNativeEntryProviderTest {
    private val provider = AndroidNativeEntryProvider(loadNativeEntryFactories())

    @Test
    fun `GIVEN every route and main tab WHEN asking for their entries THEN each has a native entry`() {
        // Given
        val routes = NavRoute::class.findConcreteSubclasses().map { route -> route.createSample() as NavRoute }

        // When
        val missing = routes.filter { route -> runCatching { provider.entryFor(route) }.isFailure }

        // Then
        assertTrue(routes.containsAll(listOf(MainNavRoute, MainNavRouteDestination.Books)))
        assertEquals(emptyList(), missing)
    }

    @Test
    fun `GIVEN a key no factory draws WHEN asking for its entry THEN fails`() {
        // Given
        val key = UnknownKey

        // When
        val result = runCatching { provider.entryFor(key) }

        // Then
        assertIs<IllegalStateException>(result.exceptionOrNull())
    }
}

private data object UnknownKey : NavKey

private fun KClass<*>.findConcreteSubclasses(): List<KClass<*>> = if (isSealed) {
    sealedSubclasses.flatMap { subclass -> subclass.findConcreteSubclasses() }
} else {
    listOf(this)
}

// Why: a factory only checks the route's type, so any value of each argument will do.
private fun KClass<*>.createSample(): Any = objectInstance ?: when {
    isSealed -> sealedSubclasses.first().createSample()

    java.isEnum -> java.enumConstants.first()

    this == File::class -> File("sample")

    else -> {
        val constructor = checkNotNull(primaryConstructor) { "No primary constructor to build $this" }
        constructor.isAccessible = true
        constructor.callBy(
            constructor.parameters
                .filterNot { parameter -> parameter.isOptional }
                .associateWith { parameter -> parameter.type.createSampleValue() },
        )
    }
}

private fun KType.createSampleValue(): Any? = if (isMarkedNullable) {
    null
} else {
    when (val type = classifier as KClass<*>) {
        Int::class -> 1
        Long::class -> 1L
        String::class -> "sample"
        Boolean::class -> false
        List::class -> emptyList<Any>()
        else -> type.createSample()
    }
}
