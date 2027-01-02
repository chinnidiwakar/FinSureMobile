package com.finsure.mobile

import androidx.compose.ui.unit.dp
import com.finsure.mobile.core.designsystem.bottomNavMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BottomNavLayoutTest {

    @Test
    fun narrowPhoneDockKeepsFiveTabIconsWellSeparated() {
        listOf(320f, 360f, 390f).forEach { width ->
            val metrics = bottomNavMetrics(width.dp, isCompact = false)
            val capsuleWidth = width -
                metrics.horizontalPadding.value * 2f -
                2f * (metrics.sideButtonSize.value + metrics.sideGap.value)
            val tabWidth = capsuleWidth / 5f
            assertTrue(
                "width=$width tab=$tabWidth icon=${metrics.tabIconSize.value}",
                tabWidth - metrics.tabIconSize.value >= 12f,
            )
        }
    }

    @Test
    fun widePhoneKeepsOriginalDockSizes() {
        val metrics = bottomNavMetrics(412.dp, isCompact = false)
        assertEquals(64f, metrics.sideButtonSize.value)
        assertEquals(16f, metrics.horizontalPadding.value)
        assertEquals(8f, metrics.sideGap.value)
        assertEquals(64f, metrics.capsuleHeight.value)
    }

    @Test
    fun compactModeShortensCapsuleAndKeepsRoom() {
        val expanded = bottomNavMetrics(360.dp, isCompact = false)
        val compact = bottomNavMetrics(360.dp, isCompact = true)
        assertEquals(64f, expanded.capsuleHeight.value)
        assertEquals(56f, compact.capsuleHeight.value)
        assertTrue(compact.sideButtonSize.value < expanded.sideButtonSize.value || compact.sideButtonSize.value == expanded.sideButtonSize.value)
        assertTrue(compact.activeTabPadding.value <= expanded.activeTabPadding.value)
    }
}
