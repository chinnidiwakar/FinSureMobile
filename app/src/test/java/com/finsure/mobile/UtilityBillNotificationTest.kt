package com.finsure.mobile

import com.finsure.mobile.core.sms.UtilityBillNotification
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UtilityBillNotificationTest {

    private val sample = "Electricity Bill for SCNO:112419M025096668 is Generated\n" +
        "Dear Consumer, Your Electricity bill for Service Number:112419M025096668 " +
        "for this month(DEC-2026) has been generated. Total due amount Rs.267/-. " +
        "Please pay by the due date(23-12-2026) to avoid late fees. Date:10-DEC-2026"

    @Test
    fun matchesApepdclBillNotification() {
        assertTrue(UtilityBillNotification.isUtilityBillNotification(sample))
        assertTrue(
            UtilityBillNotification.isUtilityBillNotification(
                sample.replace("112419M025096668", "112419M025370593").replace("267", "78"),
            ),
        )
    }

    @Test
    fun ignoresPartialAndUnrelatedNotifications() {
        assertFalse(UtilityBillNotification.isUtilityBillNotification(""))
        assertFalse(UtilityBillNotification.isUtilityBillNotification("Your order has been delivered. Tap to view."))
        assertFalse(
            UtilityBillNotification.isUtilityBillNotification(
                "Electricity Bill for SCNO:112419M025096668 is Generated",
            ),
        )
        assertFalse(
            UtilityBillNotification.isUtilityBillNotification(
                "Electricity bill generated. Total due amount Rs.267/-. Pay by due date(23-12-2026)",
            ),
        )
    }
}
