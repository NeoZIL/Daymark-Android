package dev.neozil.daymark

import androidx.compose.ui.graphics.toArgb
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.neozil.daymark.ui.screens.pickerColorFromHex
import dev.neozil.daymark.ui.screens.pickerColorFromHsv
import dev.neozil.daymark.ui.screens.pickerHex
import dev.neozil.daymark.ui.screens.pickerHsv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DaymarkColorMathTest {
    @Test
    fun rgbHexAndArgbHexRoundTripExactly() {
        val rgb = pickerColorFromHex("#336699")
        assertEquals(0xFF336699.toInt(), rgb.toArgb())
        assertEquals("#FF336699", pickerHex(rgb))

        val argb = pickerColorFromHex("#80336699")
        assertEquals(0x80336699.toInt(), argb.toArgb())
        assertEquals("#80336699", pickerHex(argb))
    }

    @Test
    fun hsvConversionPreservesRgbWithinOneChannelStep() {
        val original = pickerColorFromHex("#7D3CB5")
        val hsv = pickerHsv(original)
        val roundTripped = pickerColorFromHsv(hsv[0], hsv[1], hsv[2], 255).toArgb()
        val expected = original.toArgb()

        val redDelta = kotlin.math.abs(android.graphics.Color.red(expected) - android.graphics.Color.red(roundTripped))
        val greenDelta = kotlin.math.abs(android.graphics.Color.green(expected) - android.graphics.Color.green(roundTripped))
        val blueDelta = kotlin.math.abs(android.graphics.Color.blue(expected) - android.graphics.Color.blue(roundTripped))

        assertTrue("Red channel differs by more than one", redDelta <= 1)
        assertTrue("Green channel differs by more than one", greenDelta <= 1)
        assertTrue("Blue channel differs by more than one", blueDelta <= 1)
    }

    @Test
    fun hsvChannelsClampToDocumentedRangesAndPreserveAlpha() {
        val color = pickerColorFromHsv(
            hue = 400f,
            saturation = 1.5f,
            value = -0.5f,
            alpha = 128
        )
        val argb = color.toArgb()

        assertEquals(128, android.graphics.Color.alpha(argb))
        assertEquals(0, android.graphics.Color.red(argb))
        assertEquals(0, android.graphics.Color.green(argb))
        assertEquals(0, android.graphics.Color.blue(argb))
    }
}
