package com.discgolf.card

import com.discgolf.card.data.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeModeTest {

    @Test
    fun `each stored enum name round-trips`() {
        ThemeMode.entries.forEach { mode ->
            assertEquals(mode, ThemeMode.fromStored(mode.name))
        }
    }

    @Test
    fun `known names map to their values`() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStored("SYSTEM"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStored("LIGHT"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromStored("DARK"))
    }

    @Test
    fun `null falls back to system`() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStored(null))
    }

    @Test
    fun `unknown value falls back to system`() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStored("SEPIA"))
    }

    @Test
    fun `stored value is the enum name`() {
        ThemeMode.entries.forEach { mode ->
            assertEquals(mode.name, mode.toString())
        }
    }
}
