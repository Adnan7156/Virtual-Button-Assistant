package com.example

import com.example.data.*
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun defaultSettings_hasLongPressOnlyProtectionAndCustomizations() {
        val settings = AppSettings()
        assertEquals(PowerTriggerRequirement.LONG_PRESS_ONLY, settings.powerTriggerRequirement)
        assertEquals(600L, settings.longPressDurationMs)
        assertEquals(450L, settings.doubleTapTimeoutMs)
        assertEquals(OverlayShape.PILL_CAPSULE, settings.overlayShape)
        assertEquals(ButtonAnimationStyle.SCALE_BOUNCE, settings.buttonAnimationStyle)
        assertEquals(OverlayBackgroundStyle.FROSTED_GLASS, settings.backgroundStyle)
        assertEquals(92, settings.transparencyPercent)
    }

    @Test
    fun powerTriggerRequirement_enumNamesAndDisplay() {
        assertTrue(PowerTriggerRequirement.LONG_PRESS_ONLY.displayName.contains("Long-Press Only"))
        assertTrue(PowerTriggerRequirement.DOUBLE_TAP.displayName.contains("Double-Tap"))
        assertTrue(PowerTriggerRequirement.SINGLE_TAP.displayName.contains("Single Tap"))
    }

    @Test
    fun customizationEnums_haveValidEntries() {
        assertEquals(5, OverlayShape.values().size)
        assertEquals(5, ButtonAnimationStyle.values().size)
        assertEquals(4, OverlayBackgroundStyle.values().size)
        assertEquals(8, AppTheme.values().size)
    }
}
