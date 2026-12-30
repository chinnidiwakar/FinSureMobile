package com.finsure.mobile

import androidx.compose.ui.graphics.Color
import com.finsure.mobile.core.designsystem.AmoledFinColors
import com.finsure.mobile.core.designsystem.DarkFinColors
import com.finsure.mobile.core.designsystem.FinColors
import com.finsure.mobile.core.designsystem.LightFinColors
import com.finsure.mobile.core.designsystem.contrastRatio
import org.junit.Assert.assertTrue
import org.junit.Test

class FinColorContrastTest {

    @Test
    fun mutedTextMeetsAaOnLightSurfaces() {
        assertMutedReadable(LightFinColors)
    }

    @Test
    fun mutedTextMeetsAaOnDarkSurfaces() {
        assertMutedReadable(DarkFinColors)
    }

    @Test
    fun mutedTextMeetsAaOnAmoledSurfaces() {
        assertMutedReadable(AmoledFinColors)
    }

    @Test
    fun mutedTextStaysQuieterThanSecondaryInLightAndDark() {
        listOf(LightFinColors, DarkFinColors, AmoledFinColors).forEach { colors ->
            val muted = contrastRatio(colors.textMuted, colors.surfacePrimary)
            val secondary = contrastRatio(colors.textSecondary, colors.surfacePrimary)
            assertTrue(
                "${themeName(colors)} muted $muted should stay below secondary $secondary",
                muted < secondary,
            )
        }
    }

    private fun assertMutedReadable(colors: FinColors) {
        val surfaces = listOf(
            "canvas" to colors.bgCanvas,
            "surfacePrimary" to colors.surfacePrimary,
            "surfaceSecondary" to colors.surfaceSecondary,
            "surfaceTertiary" to colors.surfaceTertiary,
        )
        surfaces.forEach { (name, surface) ->
            val ratio = contrastRatio(colors.textMuted, surface)
            assertTrue(
                "${themeName(colors)} muted on $name is $ratio, needs 4.5",
                ratio >= 4.5,
            )
        }
    }

    private fun themeName(colors: FinColors): String = when {
        colors.isAmoled -> "amoled"
        colors.isDark -> "dark"
        else -> "light"
    }
}

class ContrastRatioSanityTest {
    @Test
    fun blackOnWhiteIsTwentyOneToOne() {
        val ratio = contrastRatio(Color.Black, Color.White)
        assertTrue(ratio > 20.9 && ratio < 21.1)
    }
}
