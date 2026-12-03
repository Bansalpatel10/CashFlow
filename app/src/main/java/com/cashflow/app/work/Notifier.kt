package com.cashflow.app.work

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.cashflow.app.MainActivity
import com.cashflow.app.R

object Notifier {
    const val CH_BUDGET = "budget_alerts"
    const val CH_BILLS = "bill_reminders"
    const val CH_DAILY = "daily_reminder"

    fun createChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH_BUDGET, "Budget alerts", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "Warns when you are close to or over a budget" }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_BILLS, "Bill reminders", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "Upcoming and overdue bills" }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_DAILY, "Daily reminder", NotificationManager.IMPORTANCE_LOW)
                .apply { description = "Evening nudge to log your spending" }
        )
    }

    @SuppressLint("MissingPermission")
    fun show(ctx: Context, channel: String, id: Int, title: String, text: String) {
        val nm = NotificationManagerCompat.from(ctx)
        if (!nm.areNotificationsEnabled()) return
        val open = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        nm.notify(id, n)
    }
}
