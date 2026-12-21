package com.finsure.mobile.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.finsure.mobile.MainActivity
import com.finsure.mobile.R
import com.finsure.mobile.core.util.CurrencyFormatter
import com.finsure.mobile.data.model.BillDto
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object FinSureNotifier {
    const val CHANNEL_STATEMENTS = "finsure_statements"
    const val CHANNEL_TRANSACTIONS = "finsure_transactions"
    const val CHANNEL_BILLS_DUE = "finsure_bills_due"

    private val DUE_DATE_FMT = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val statements = NotificationChannel(
            CHANNEL_STATEMENTS,
            "Credit card statements",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Alerts when a new credit card statement is detected by FinOS"
        }
        val transactions = NotificationChannel(
            CHANNEL_TRANSACTIONS,
            "New transactions",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Alerts when new transactions are fetched by FinOS"
        }
        val billsDue = NotificationChannel(
            CHANNEL_BILLS_DUE,
            "Bills due today",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Daily reminders for open bills due today"
        }
        manager.createNotificationChannel(statements)
        manager.createNotificationChannel(transactions)
        manager.createNotificationChannel(billsDue)
    }

    private fun canNotify(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        }
        return true
    }

    private fun openAppIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun notifyStatement(context: Context, bill: BillDto) {
        if (!canNotify(context)) return
        ensureChannels(context)
        val formattedAmount = CurrencyFormatter.formatInr(bill.amountDue, showDecimals = true)
        val dueLabel = runCatching { LocalDate.parse(bill.dueDate).format(DUE_DATE_FMT) }
            .getOrDefault(bill.dueDate)
        val body = "$formattedAmount is due for your ${bill.biller}, to be paid by $dueLabel."

        val notification = NotificationCompat.Builder(context, CHANNEL_STATEMENTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Your credit card statement is here!")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context, bill.id.hashCode()))
            .build()

        NotificationManagerCompat.from(context).notify(bill.id.hashCode(), notification)
    }

    fun notifyBillDueToday(context: Context, bill: BillDto) {
        if (!canNotify(context)) return
        ensureChannels(context)
        val formattedAmount = CurrencyFormatter.formatInr(bill.amountDue, showDecimals = true)
        val body = "$formattedAmount is due today for ${bill.biller}."

        val notification = NotificationCompat.Builder(context, CHANNEL_BILLS_DUE)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Bill due today")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context, ("due_" + bill.id).hashCode()))
            .build()

        NotificationManagerCompat.from(context).notify(("due_" + bill.id).hashCode(), notification)
    }

    fun notifyNewTransactions(context: Context, accountId: String, accountLabel: String, count: Int) {
        if (!canNotify(context) || count <= 0) return
        ensureChannels(context)
        val plural = if (count == 1) "transaction" else "transactions"
        val body = "$count new $plural fetched for your $accountLabel."

        val notification = NotificationCompat.Builder(context, CHANNEL_TRANSACTIONS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("New transactions fetched.")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context, accountId.hashCode()))
            .build()

        NotificationManagerCompat.from(context).notify(accountId.hashCode() xor 0x54584E, notification)
    }
}
