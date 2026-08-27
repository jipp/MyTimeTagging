package de.wobilix.mytimetagging

import de.wobilix.ui.haptics.HapticEngine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SharedCommonTest {

    @Test
    fun hapticEngineInterfaceStability() {
        val mockHaptic = object : HapticEngine {
            var successCalled = false
            override fun success() { successCalled = true }
            override fun confirm() {}
            override fun warning() {}
        }
        mockHaptic.success()
        assertTrue(mockHaptic.successCalled)
    }

    @Test
    fun example() {
        assertEquals(3, 1 + 2)
    }
}