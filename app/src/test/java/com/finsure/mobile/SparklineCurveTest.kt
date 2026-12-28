package com.finsure.mobile

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.finsure.mobile.feature.dashboard.SparklineSegment
import com.finsure.mobile.feature.dashboard.cubicPoint
import com.finsure.mobile.feature.dashboard.sparklineColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SparklineCurveTest {

    @Test
    fun sparklineColorPicksGreenRedAndGray() {
        val gain = Color.Green
        val loss = Color.Red
        val stale = Color.Gray

        assertEquals(gain, sparklineColor(isPositive = true, isStale = false, gain = gain, loss = loss, stale = stale))
        assertEquals(loss, sparklineColor(isPositive = false, isStale = false, gain = gain, loss = loss, stale = stale))
        // Stale wins over both trend directions.
        assertEquals(stale, sparklineColor(isPositive = true, isStale = true, gain = gain, loss = loss, stale = stale))
        assertEquals(stale, sparklineColor(isPositive = false, isStale = true, gain = gain, loss = loss, stale = stale))
    }

    @Test
    fun cubicSegmentPassesThroughEndpointsAndBowsAwayFromChord() {
        val p0 = Offset(0f, 100f)
        val p1 = Offset(120f, 20f)
        val segment = SparklineSegment(
            p0 = p0,
            cp1 = Offset(30f, 80f),
            cp2 = Offset(90f, 20f),
            p1 = p1,
        )
        assertEquals(p0, cubicPoint(segment, 0f))
        assertEquals(p1, cubicPoint(segment, 1f))

        val mid = cubicPoint(segment, 0.5f)
        val chordMid = Offset((p0.x + p1.x) / 2f, (p0.y + p1.y) / 2f)
        assertNotEquals(chordMid.y, mid.y, 0.001f)
        // Smooth curve stays monotonic in x between its endpoints.
        assertEquals(60f, mid.x, 0.001f)
    }
}
