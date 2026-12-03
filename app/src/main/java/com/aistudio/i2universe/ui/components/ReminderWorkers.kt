package com.aistudio.i2universe.ui.components

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.aistudio.i2universe.I2UniverseApplication
import com.aistudio.i2universe.domain.CycleEngine
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

class UniverseReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? I2UniverseApplication ?: return Result.success()
        val repo = app.repository
        val state = repo.state.value
        val viewer = state.activeViewer
        val ws = state.workspace

        // Respect quiet hours
        if (ws.quietHoursEnabled[viewer] == true) return Result.success()

        // 1. Deliver due scheduled messages
        val nowIso = Instant.now().toString()
        val dueMessages = state.messages.filter { !it.scheduledFor.isNullOrBlank() && it.scheduledFor <= nowIso }
        if (dueMessages.isNotEmpty()) {
            repo.deliverDueScheduledMessages(nowIso)
            NotificationHelper.postPartnerNotification(
                context = applicationContext,
                title = "Scheduled Note Delivered",
                body = "${dueMessages.size} scheduled message(s) posted to your sanctuary chat.",
                urgent = false,
                notificationId = 4101
            )
            repo.logNotificationHistory("scheduled_message", "Scheduled Note Delivered", "${dueMessages.size} scheduled message(s) posted.")
        }

        if (!ws.scheduledRemindersEnabled) return Result.success()

        val today = LocalDate.now()

        // 2. Countdowns & Anniversary reminders (today or tomorrow)
        ws.countdowns.forEach { cd ->
            val days = runCatching { ChronoUnit.DAYS.between(today, LocalDate.parse(cd.targetIso)) }.getOrNull()
            if (days != null && days in 0L..1L) {
                val label = if (days == 0L) "Today" else "Tomorrow"
                NotificationHelper.postPartnerNotification(
                    context = applicationContext,
                    title = "${cd.emoji} ${cd.title}",
                    body = "$label (${cd.targetIso}) — celebration reminder in I² Universe.",
                    urgent = false,
                    notificationId = 4200 + (cd.id % 500).toInt()
                )
            }
        }

        // 3. Time capsules unlocking today
        val todayStr = today.toString()
        val unlockingToday = state.capsules.filter { it.unlockDate == todayStr && !it.openedByRecipient }
        if (unlockingToday.isNotEmpty()) {
            NotificationHelper.postPartnerNotification(
                context = applicationContext,
                title = "⏳ Time Capsule Unlocked!",
                body = "${unlockingToday.first().title} is ready to open today in Our Life.",
                urgent = false,
                notificationId = 4301
            )
        }

        // 4. Privacy-neutral cycle reminder if opted in
        if (ws.periodRemindersEnabled && state.cyclePeriods.isNotEmpty()) {
            val insights = CycleEngine.computeInsights(state.cyclePeriods, today)
            val nextStart = insights.estimatedNextPeriodStart?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val daysUntil = nextStart?.let { ChronoUnit.DAYS.between(today, it) }
            if (daysUntil != null && daysUntil in 0L..2L) {
                NotificationHelper.postPartnerNotification(
                    context = applicationContext,
                    title = "I² Wellness Check-In",
                    body = "You have an upcoming private wellness window reminder inside Profile & Care.",
                    urgent = false,
                    notificationId = 4401
                )
            }
        }

        return Result.success()
    }
}

object ReminderScheduler {
    private const val PERIODIC_WORK_NAME = "i2_universe_periodic_reminders"

    fun schedulePeriodicReminders(context: Context) {
        val request = PeriodicWorkRequestBuilder<UniverseReminderWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun triggerImmediateCheck(context: Context) {
        val oneShot = OneTimeWorkRequestBuilder<UniverseReminderWorker>().build()
        WorkManager.getInstance(context).enqueue(oneShot)
    }
}
