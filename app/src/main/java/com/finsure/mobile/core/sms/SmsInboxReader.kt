package com.finsure.mobile.core.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat

/**
 * Reads recent bank SMS from the device inbox. Returns an empty list without
 * READ_SMS instead of throwing: the caller shows the permission prompt.
 */
fun readRecentInbox(context: Context, days: Int = 7): List<InboxSms> {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) {
        return emptyList()
    }
    val cutoff = System.currentTimeMillis() - days.toLong() * 86_400_000L
    val projection = arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE)
    val cursor = context.contentResolver.query(
        Telephony.Sms.Inbox.CONTENT_URI,
        projection,
        "${Telephony.Sms.DATE} >= ?",
        arrayOf(cutoff.toString()),
        "${Telephony.Sms.DATE} DESC",
    ) ?: return emptyList()
    return cursor.use { c ->
        val addr = c.getColumnIndex(Telephony.Sms.ADDRESS)
        val body = c.getColumnIndex(Telephony.Sms.BODY)
        val date = c.getColumnIndex(Telephony.Sms.DATE)
        buildList {
            while (c.moveToNext()) {
                add(
                    InboxSms(
                        sender = c.getString(addr).orEmpty(),
                        body = c.getString(body).orEmpty(),
                        dateMillis = c.getLong(date),
                    ),
                )
            }
        }
    }
}
