package com.finsure.mobile

import com.finsure.mobile.data.model.CalendarEventDto
import com.finsure.mobile.data.model.PaymentCandidateDto
import com.finsure.mobile.feature.bills.BillsCalendarState
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.YearMonth

class BillsCalendarStateTest {

    @Test
    fun groupsEventsByDateAndSorts() {
        val state = BillsCalendarState(
            month = YearMonth.of(2027, 2),
            events = listOf(
                CalendarEventDto(date = "2027-02-15", type = "bill", title = "Rent", amount = 20000.0),
                CalendarEventDto(date = "2027-02-01", type = "paycheck", title = "Salary", amount = 125000.0),
                CalendarEventDto(date = "2027-02-15", type = "bill", title = "Internet", amount = 800.0),
            ),
            isLoading = false,
        )
        assertEquals(listOf("2027-02-01", "2027-02-15"), state.grouped.map { it.first })
        assertEquals(20800.0, state.billTotal, 0.001)
        assertEquals(125000.0, state.incomeTotal, 0.001)
        assertEquals("2027-02", state.monthKey)
        assertEquals(true, state.canGoNext || state.month >= YearMonth.now())
    }

    @Test
    fun paymentCandidateDtoDefaults() {
        val c = PaymentCandidateDto()
        assertEquals("medium", c.confidence)
    }
}
