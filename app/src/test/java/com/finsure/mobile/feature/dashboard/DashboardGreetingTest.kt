package com.finsure.mobile.feature.dashboard

import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardGreetingTest {

    @Test
    fun returnsTimeAppropriateGreetingWithFirstName() {
        assertEquals("Good morning, Arjun", dashboardGreeting(5, "Arjun Kumar"))
        assertEquals("Good morning, Arjun", dashboardGreeting(11, "Arjun Kumar"))
        assertEquals("Good afternoon, Arjun", dashboardGreeting(12, "Arjun Kumar"))
        assertEquals("Good afternoon, Arjun", dashboardGreeting(16, "Arjun Kumar"))
        assertEquals("Good evening, Arjun", dashboardGreeting(17, "Arjun Kumar"))
        assertEquals("Good evening, Arjun", dashboardGreeting(21, "Arjun Kumar"))
        assertEquals("Good night, Arjun", dashboardGreeting(22, "Arjun Kumar"))
        assertEquals("Good night, Arjun", dashboardGreeting(0, "Arjun Kumar"))
        assertEquals("Good night, Arjun", dashboardGreeting(4, "Arjun Kumar"))
    }

    @Test
    fun handlesBlankUserName() {
        assertEquals("Good morning", dashboardGreeting(9, ""))
        assertEquals("Good evening", dashboardGreeting(19, "   "))
    }
}
