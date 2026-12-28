package com.finsure.mobile

import com.finsure.mobile.core.adaptive.FinPosture
import com.finsure.mobile.core.adaptive.FinWindowClass
import com.finsure.mobile.core.adaptive.classifyFinHinge
import com.finsure.mobile.core.adaptive.finAdaptiveLayoutFor
import com.finsure.mobile.core.adaptive.finWindowClassFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveLayoutPolicyTest {

    @Test
    fun windowClassFollowsBreakpoints() {
        assertEquals(FinWindowClass.Compact, finWindowClassFor(359f))
        assertEquals(FinWindowClass.Compact, finWindowClassFor(599f))
        assertEquals(FinWindowClass.Medium, finWindowClassFor(600f))
        assertEquals(FinWindowClass.Medium, finWindowClassFor(839f))
        assertEquals(FinWindowClass.Expanded, finWindowClassFor(840f))
        assertEquals(FinWindowClass.Expanded, finWindowClassFor(1199f))
        assertEquals(FinWindowClass.Large, finWindowClassFor(1200f))
        assertEquals(FinWindowClass.Large, finWindowClassFor(1600f))
    }

    @Test
    fun phonePortraitUsesCompactShell() {
        val layout = finAdaptiveLayoutFor(360f, 800f)
        assertEquals(FinWindowClass.Compact, layout.windowClass)
        assertFalse(layout.useTabletShell)
        assertFalse(layout.masterDetail)
        assertEquals(600f, layout.contentMaxWidth.value)
        assertEquals(112f, layout.bottomContentPadding.value)
    }

    @Test
    fun phoneLandscapeStaysOnPhoneShell() {
        val layout = finAdaptiveLayoutFor(800f, 400f)
        assertEquals(FinWindowClass.Compact, layout.windowClass)
        assertFalse(layout.useTabletShell)
        assertFalse(layout.masterDetail)
        assertEquals(0f, layout.railWidth.value)
    }

    @Test
    fun tabletPortraitUsesRailWithoutMasterDetail() {
        val layout = finAdaptiveLayoutFor(800f, 1280f)
        assertEquals(FinWindowClass.Medium, layout.windowClass)
        assertTrue(layout.useTabletShell)
        assertFalse(layout.masterDetail)
        assertEquals(2, layout.columns)
        assertEquals(96f, layout.railWidth.value)
        assertFalse(layout.railExtended)
    }

    @Test
    fun tabletLandscapeUsesMasterDetailAndExtendedRail() {
        val layout = finAdaptiveLayoutFor(1280f, 800f)
        assertEquals(FinWindowClass.Large, layout.windowClass)
        assertTrue(layout.useTabletShell)
        assertTrue(layout.masterDetail)
        assertTrue(layout.railExtended)
        assertEquals(3, layout.columns)
    }

    @Test
    fun expandedTabletUsesMasterDetail() {
        val layout = finAdaptiveLayoutFor(1000f, 700f)
        assertEquals(FinWindowClass.Expanded, layout.windowClass)
        assertTrue(layout.useTabletShell)
        assertTrue(layout.masterDetail)
        assertFalse(layout.railExtended)
    }

    @Test
    fun narrowSplitWindowFallsBackToCompact() {
        val layout = finAdaptiveLayoutFor(380f, 800f)
        assertFalse(layout.useTabletShell)
        assertFalse(layout.masterDetail)
    }

    @Test
    fun hingeClassificationCoversPostures() {
        val flat = classifyFinHinge(isSeparating = false, isVertical = true, isHalfOpened = false)
        assertFalse(flat.isSeparating)
        assertEquals(FinPosture.Flat, flat.posture)

        val book = classifyFinHinge(isSeparating = true, isVertical = true, isHalfOpened = true)
        assertTrue(book.isSeparating)
        assertTrue(book.isVertical)
        assertEquals(FinPosture.Book, book.posture)

        val tabletop = classifyFinHinge(isSeparating = true, isVertical = false, isHalfOpened = true)
        assertTrue(tabletop.isSeparating)
        assertFalse(tabletop.isVertical)
        assertEquals(FinPosture.Tabletop, tabletop.posture)

        val halfOpened = classifyFinHinge(isSeparating = true, isVertical = false, isHalfOpened = false)
        assertEquals(FinPosture.HalfOpened, halfOpened.posture)
    }
}
