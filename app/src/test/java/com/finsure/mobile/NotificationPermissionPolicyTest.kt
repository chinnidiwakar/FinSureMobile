package com.finsure.mobile

import com.finsure.mobile.core.notifications.NotificationPermissionPolicy
import com.finsure.mobile.core.notifications.NotificationPermissionStatus
import com.finsure.mobile.core.notifications.shouldProcessAlerts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPermissionPolicyTest {

    @Test
    fun runtimeRequestOnlyNeededOnAndroid13Plus() {
        assertFalse(NotificationPermissionPolicy.needsRuntimeRequest(32))
        assertTrue(NotificationPermissionPolicy.needsRuntimeRequest(33))
        assertTrue(NotificationPermissionPolicy.needsRuntimeRequest(34))
    }

    @Test
    fun runtimeGrantMatrix() {
        assertTrue(NotificationPermissionPolicy.isGranted(32, runtimeGranted = false))
        assertFalse(NotificationPermissionPolicy.isGranted(33, runtimeGranted = false))
        assertTrue(NotificationPermissionPolicy.isGranted(33, runtimeGranted = true))
    }

    @Test
    fun permanentlyDeniedOnlyAfterAskWithoutRationale() {
        assertTrue(
            NotificationPermissionPolicy.isPermanentlyDenied(
                sdk = 33,
                granted = false,
                askedBefore = true,
                shouldShowRationale = false,
            ),
        )
        assertFalse(
            NotificationPermissionPolicy.isPermanentlyDenied(
                sdk = 33,
                granted = false,
                askedBefore = true,
                shouldShowRationale = true,
            ),
        )
        assertFalse(
            NotificationPermissionPolicy.isPermanentlyDenied(
                sdk = 33,
                granted = false,
                askedBefore = false,
                shouldShowRationale = false,
            ),
        )
        assertFalse(
            NotificationPermissionPolicy.isPermanentlyDenied(
                sdk = 33,
                granted = true,
                askedBefore = true,
                shouldShowRationale = false,
            ),
        )
        // Pre-33 never reports a permanently denied runtime permission.
        assertFalse(
            NotificationPermissionPolicy.isPermanentlyDenied(
                sdk = 32,
                granted = false,
                askedBefore = true,
                shouldShowRationale = false,
            ),
        )
    }

    @Test
    fun statusMatrixCoversRuntimeAndAppToggle() {
        assertEquals(
            NotificationPermissionStatus.ALLOWED,
            NotificationPermissionPolicy.statusFor(33, true, true, false, false),
        )
        assertEquals(
            NotificationPermissionStatus.BLOCKED,
            NotificationPermissionPolicy.statusFor(33, true, false, false, false),
        )
        assertEquals(
            NotificationPermissionStatus.NOT_ALLOWED,
            NotificationPermissionPolicy.statusFor(33, false, true, false, false),
        )
        assertEquals(
            NotificationPermissionStatus.NOT_ALLOWED,
            NotificationPermissionPolicy.statusFor(33, false, true, true, true),
        )
        assertEquals(
            NotificationPermissionStatus.BLOCKED,
            NotificationPermissionPolicy.statusFor(33, false, true, true, false),
        )
        // Pre-33 runtimeGranted is irrelevant; app toggle still drives BLOCKED.
        assertEquals(
            NotificationPermissionStatus.ALLOWED,
            NotificationPermissionPolicy.statusFor(30, false, true, false, false),
        )
        assertEquals(
            NotificationPermissionStatus.BLOCKED,
            NotificationPermissionPolicy.statusFor(30, false, false, false, false),
        )
    }

    @Test
    fun alertsOnlyProcessedWhenEnabledAndPostable() {
        assertTrue(shouldProcessAlerts(alertsEnabled = true, canNotify = true))
        assertFalse(shouldProcessAlerts(alertsEnabled = true, canNotify = false))
        assertFalse(shouldProcessAlerts(alertsEnabled = false, canNotify = true))
        assertFalse(shouldProcessAlerts(alertsEnabled = false, canNotify = false))
    }
}
