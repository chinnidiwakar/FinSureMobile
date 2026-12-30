package com.finsure.mobile.feature.dashboard

import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardHeroLabelTest {

    @Test
    fun defaultHeroLabelIsNetWorth() {
        assertEquals("NET WORTH", dashboardHeroLabel(null))
        assertEquals("NET WORTH", dashboardHeroLabel(""))
    }

    @Test
    fun scrubbedHeroLabelKeepsNetWorthAndDate() {
        assertEquals("NET WORTH · 30 Dec", dashboardHeroLabel("2026-12-30"))
    }
}
