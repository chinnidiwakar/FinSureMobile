package com.finsure.mobile.core.sms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RetryJobIdAllocatorTest {
    @Test
    fun skipsOccupiedSlotsAndReturnsNextFreeId() {
        assertEquals(5202, allocateRetryJobId(5200, 4, setOf(5200, 5201)))
    }

    @Test
    fun returnsNullWhenEverySlotIsOccupied() {
        assertNull(allocateRetryJobId(5200, 2, setOf(5200, 5201)))
    }
}
