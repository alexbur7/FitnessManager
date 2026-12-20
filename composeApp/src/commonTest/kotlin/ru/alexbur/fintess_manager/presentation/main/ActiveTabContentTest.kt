package ru.alexbur.fintess_manager.presentation.main

import androidx.compose.runtime.AbstractApplier
import androidx.compose.runtime.Composition
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ActiveTabContentTest {
    @Test
    fun `only the visible tab can handle back and the client stack survives switching`() =
        runTest {
            val recomposer = Recomposer(coroutineContext)
            val composition = Composition(EmptyApplier(), recomposer)
            val handlers = mutableMapOf<BottomNavTab, () -> Boolean>()
            lateinit var activeScreen: MutableState<String>

            fun show(tab: BottomNavTab) {
                composition.setContent {
                    ActiveTabContent(tab) { visible ->
                        val screen = rememberSaveable { mutableStateOf(visible.name) }
                        DisposableEffect(visible) {
                            activeScreen = screen
                            handlers[visible] = {
                                val canPop = screen.value != visible.name
                                screen.value = visible.name
                                canPop
                            }
                            onDispose { handlers.remove(visible) }
                        }
                    }
                }
                assertEquals(setOf(tab), handlers.keys)
            }

            try {
                show(BottomNavTab.Clients)
                activeScreen.value = "client/41"
                show(BottomNavTab.Schedule)
                assertFalse(handlers.values.single()())
                show(BottomNavTab.Clients)
                assertEquals("client/41", activeScreen.value)
                assertTrue(handlers.values.single()())
                assertFalse(handlers.values.single()())
            } finally {
                composition.dispose()
                recomposer.cancel()
            }
        }

    private class EmptyApplier : AbstractApplier<Unit>(Unit) {
        override fun insertTopDown(
            index: Int,
            instance: Unit,
        ) = Unit

        override fun insertBottomUp(
            index: Int,
            instance: Unit,
        ) = Unit

        override fun remove(
            index: Int,
            count: Int,
        ) = Unit

        override fun move(
            from: Int,
            to: Int,
            count: Int,
        ) = Unit

        override fun onClear() = Unit
    }
}
