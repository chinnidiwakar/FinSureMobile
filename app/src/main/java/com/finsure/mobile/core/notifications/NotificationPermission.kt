package com.finsure.mobile.core.notifications

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/**
 * Pure, JVM-testable notification permission decisions for Android 13+ runtime
 * permission plus the app-level notification toggle.
 */
object NotificationPermissionPolicy {
    const val TIRAMISU_SDK = Build.VERSION_CODES.TIRAMISU

    /** Android 13+ requires the POST_NOTIFICATIONS runtime permission. */
    fun needsRuntimeRequest(sdk: Int): Boolean = sdk >= TIRAMISU_SDK

    /** Whether notification posting is permitted by the runtime permission layer. */
    fun isGranted(sdk: Int, runtimeGranted: Boolean): Boolean =
        !needsRuntimeRequest(sdk) || runtimeGranted

    /**
     * The system will no longer show the runtime prompt once the user has denied it
     * before and [shouldShowRationale] is false (denied twice / "Don't allow").
     */
    fun isPermanentlyDenied(
        sdk: Int,
        granted: Boolean,
        askedBefore: Boolean,
        shouldShowRationale: Boolean,
    ): Boolean = needsRuntimeRequest(sdk) && !granted && askedBefore && !shouldShowRationale

    /** User-facing status for the Settings notifications row. */
    fun statusFor(
        sdk: Int,
        runtimeGranted: Boolean,
        appNotificationsEnabled: Boolean,
        askedBefore: Boolean,
        shouldShowRationale: Boolean,
    ): NotificationPermissionStatus {
        if (!isGranted(sdk, runtimeGranted)) {
            return if (isPermanentlyDenied(sdk, runtimeGranted, askedBefore, shouldShowRationale)) {
                NotificationPermissionStatus.BLOCKED
            } else {
                NotificationPermissionStatus.NOT_ALLOWED
            }
        }
        if (!appNotificationsEnabled) return NotificationPermissionStatus.BLOCKED
        return NotificationPermissionStatus.ALLOWED
    }
}

enum class NotificationPermissionStatus {
    ALLOWED,
    NOT_ALLOWED,
    BLOCKED,
}

/** Thin Android state helper around [NotificationPermissionPolicy]. */
object NotificationPermission {

    fun runtimeGranted(context: Context, sdk: Int = Build.VERSION.SDK_INT): Boolean {
        if (!NotificationPermissionPolicy.needsRuntimeRequest(sdk)) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun areNotificationsEnabled(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** Runtime permission on Android 33+ *and* app notifications not disabled in Settings. */
    fun canNotify(context: Context, sdk: Int = Build.VERSION.SDK_INT): Boolean =
        NotificationPermissionPolicy.isGranted(sdk, runtimeGranted(context, sdk)) &&
            areNotificationsEnabled(context)

    fun shouldShowRationale(activity: Activity?): Boolean {
        if (activity == null) return false
        if (!NotificationPermissionPolicy.needsRuntimeRequest(Build.VERSION.SDK_INT)) return false
        return ActivityCompat.shouldShowRequestPermissionRationale(
            activity,
            Manifest.permission.POST_NOTIFICATIONS,
        )
    }

    fun isPermanentlyDenied(context: Context, activity: Activity?, askedBefore: Boolean): Boolean =
        NotificationPermissionPolicy.isPermanentlyDenied(
            sdk = Build.VERSION.SDK_INT,
            granted = runtimeGranted(context),
            askedBefore = askedBefore,
            shouldShowRationale = shouldShowRationale(activity),
        )

    fun status(context: Context, activity: Activity?, askedBefore: Boolean): NotificationPermissionStatus =
        NotificationPermissionPolicy.statusFor(
            sdk = Build.VERSION.SDK_INT,
            runtimeGranted = runtimeGranted(context),
            appNotificationsEnabled = areNotificationsEnabled(context),
            askedBefore = askedBefore,
            shouldShowRationale = shouldShowRationale(activity),
        )

    /** Opens this app's notification settings screen (works on API 26+). */
    fun openAppNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching { context.startActivity(intent) }.isSuccess
        if (!launched) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = android.net.Uri.parse("package:${context.packageName}")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                )
            }
        }
    }
}

/** Walks a [ContextWrapper] chain to the owning Activity when there is one. */
fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return if (current is Activity) current else null
}

/**
 * Pure gate for whether the background alert checker may consume and persist
 * baseline/notified IDs. Alerts must only be marked as seen once we can actually
 * post notifications, otherwise they are silently lost while permission is blocked.
 */
fun shouldProcessAlerts(alertsEnabled: Boolean, canNotify: Boolean): Boolean =
    alertsEnabled && canNotify
