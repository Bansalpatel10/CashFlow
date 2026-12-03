package com.cashflow.app.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.cashflow.app.data.Prefs
import com.cashflow.app.data.Repo
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** Posts due recurring transactions and sends bill reminders. */
class RecurringWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result = try {
        val repo = Repo.get(applicationContext)
        repo.processRecurring()
        repo.remindBills()
        Result.success()
    } catch (e: Exception) {
        Result.retry()
    }
}

/** Evening nudge to record the day's spending. */
class DailyReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        if (Prefs(applicationContext).dailyReminder.first()) {
            Notifier.show(
                applicationContext, Notifier.CH_DAILY, 3000,
                "Anything to log today?",
                "Take a moment to record today's income and expenses in CashFlow."
            )
        }
        return Result.success()
    }
}

object Scheduler {
    fun schedule(ctx: Context) {
        val wm = WorkManager.getInstance(ctx)

        wm.enqueueUniquePeriodicWork(
            "recurring",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<RecurringWorker>(6, TimeUnit.HOURS).build()
        )

        // First run at 9 PM local time, then every 24 hours.
        val now = LocalDateTime.now()
        var target = now.toLocalDate().atTime(21, 0)
        if (!target.isAfter(now)) target = target.plusDays(1)
        val delay = Duration.between(now, target).toMillis()
        wm.enqueueUniquePeriodicWork(
            "daily_reminder",
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<DailyReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .build()
        )
    }
}
