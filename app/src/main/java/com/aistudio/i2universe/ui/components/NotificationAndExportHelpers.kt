package com.aistudio.i2universe.ui.components

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.provider.CalendarContract
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.aistudio.i2universe.I2UniverseApplication
import com.aistudio.i2universe.MainActivity
import com.aistudio.i2universe.R
import com.aistudio.i2universe.domain.CalendarEventItem
import com.aistudio.i2universe.domain.PartnerUsername
import com.aistudio.i2universe.domain.PrivacyGuard
import com.aistudio.i2universe.domain.UniverseState
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? I2UniverseApplication ?: return
        val repo = app.repository
        val viewer = repo.state.value.activeViewer
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, -1)

        when (intent.action) {
            ACTION_QUICK_REPLY -> {
                val replyText = RemoteInput.getResultsFromIntent(intent)
                    ?.getCharSequence(KEY_TEXT_REPLY)
                    ?.toString()
                    ?.trim()
                    .orEmpty()
                if (replyText.isNotEmpty()) {
                    repo.sendMessage(viewer, "text", replyText)
                    repo.logNotificationHistory("quick_reply", "Replied from notification", replyText)
                }
            }
            ACTION_QUICK_HEART -> {
                repo.sendAffection(viewer, "heart_reply", "Sent ❤️ from notification", "❤️")
            }
        }
        if (notifId != -1) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.cancel(notifId)
        }
    }

    companion object {
        const val ACTION_QUICK_REPLY = "com.aistudio.i2universe.ACTION_QUICK_REPLY"
        const val ACTION_QUICK_HEART = "com.aistudio.i2universe.ACTION_QUICK_HEART"
        const val KEY_TEXT_REPLY = "key_text_reply"
        const val EXTRA_NOTIF_ID = "extra_notif_id"
    }
}

object NotificationHelper {
    const val CHANNEL_PARTNER_PINGS = "i2_partner_pings"
    const val CHANNEL_WAKE_ALARMS = "i2_wake_alarms"

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val pings = NotificationChannel(
            CHANNEL_PARTNER_PINGS,
            "Partner Love Pings & Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Notifications for messages, daily questions, and check-ins."
        }
        val alarms = NotificationChannel(
            CHANNEL_WAKE_ALARMS,
            "Partner Wake Requests & Emergency Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "High-priority partner wake-up requests and emergency alarms."
            enableVibration(true)
        }
        nm.createNotificationChannel(pings)
        nm.createNotificationChannel(alarms)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    fun postPartnerNotification(
        context: Context,
        title: String,
        body: String,
        urgent: Boolean = false,
        notificationId: Int = (System.currentTimeMillis() % 100_000).toInt()
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val replyIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_QUICK_REPLY
            putExtra(NotificationActionReceiver.EXTRA_NOTIF_ID, notificationId)
        }
        val replyFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else PendingIntent.FLAG_UPDATE_CURRENT
        val replyPi = PendingIntent.getBroadcast(context, notificationId + 1000, replyIntent, replyFlags)
        val remoteInput = RemoteInput.Builder(NotificationActionReceiver.KEY_TEXT_REPLY)
            .setLabel("Reply to partner...")
            .build()
        val replyAction = NotificationCompat.Action.Builder(
            android.R.drawable.ic_menu_send,
            "Quick Reply",
            replyPi
        ).addRemoteInput(remoteInput).build()

        val heartIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_QUICK_HEART
            putExtra(NotificationActionReceiver.EXTRA_NOTIF_ID, notificationId)
        }
        val heartPi = PendingIntent.getBroadcast(
            context,
            notificationId + 2000,
            heartIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channel = if (urgent) CHANNEL_WAKE_ALARMS else CHANNEL_PARTNER_PINGS
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(if (urgent) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .addAction(replyAction)
            .addAction(android.R.drawable.btn_star_big_on, "❤️ Send Heart", heartPi)
            .build()
        nm.notify(notificationId, notification)
    }
}

object QrAndExportHelper {
    fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? {
        if (content.isBlank()) return null
        return runCatching {
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            for (x in 0 until sizePx) {
                for (y in 0 until sizePx) {
                    bmp.setPixel(x, y, if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE)
                }
            }
            bmp
        }.getOrNull()
    }

    fun exportCalendarIcs(context: Context, events: List<CalendarEventItem>, viewer: PartnerUsername): Boolean {
        val visible = events.filter { it.ownerUsername == viewer || it.privacy != "private" }
        val ics = buildString {
            appendLine("BEGIN:VCALENDAR")
            appendLine("VERSION:2.0")
            appendLine("PRODID:-//I2Universe//CoupleCalendar//EN")
            visible.forEach { ev ->
                val dateCompact = ev.dateKey.replace("-", "")
                val timeCompact = ev.timeStr.replace(":", "").padEnd(4, '0').take(4) + "00"
                val title = if (ev.ownerUsername != viewer && ev.privacy == "busy_only") {
                    "Busy (${ev.ownerUsername.displayName})"
                } else ev.title
                appendLine("BEGIN:VEVENT")
                appendLine("UID:i2_${ev.id}@i2universe.local")
                appendLine("DTSTART:${dateCompact}T$timeCompact")
                appendLine("SUMMARY:$title")
                appendLine("END:VEVENT")
            }
            appendLine("END:VCALENDAR")
        }
        return shareCacheFile(context, "i2_couple_calendar.ics", "text/calendar", ics.toByteArray(), "Export Couple Calendar (.ics)")
    }

    fun launchSystemCalendarInsert(context: Context, event: CalendarEventItem) {
        val startMillis = runCatching {
            val date = LocalDate.parse(event.dateKey)
            val parts = event.timeStr.split(":")
            val time = LocalTime.of(parts.getOrNull(0)?.toIntOrNull() ?: 19, parts.getOrNull(1)?.toIntOrNull() ?: 0)
            date.atTime(time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }.getOrElse { System.currentTimeMillis() }

        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, event.title)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startMillis + 3_600_000L)
        }
        runCatching { context.startActivity(intent) }
    }

    fun exportCoupleSummaryPdf(context: Context, state: UniverseState, viewer: PartnerUsername): Boolean {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply {
            color = AndroidColor.rgb(122, 28, 61)
            textSize = 22f
            isFakeBoldText = true
        }
        val headingPaint = Paint().apply {
            color = AndroidColor.rgb(40, 22, 30)
            textSize = 14f
            isFakeBoldText = true
        }
        val bodyPaint = Paint().apply {
            color = AndroidColor.rgb(65, 50, 58)
            textSize = 11.5f
        }

        var y = 52f
        canvas.drawText("I² Universe · ${state.workspace.coupleNickname}", 40f, y, titlePaint)
        y += 22f
        canvas.drawText("Privacy-Filtered Couple Report for ${viewer.displayName}", 40f, y, bodyPaint)
        y += 28f

        val completedChapters = state.chapterProgress.values.count { it.resultsUnlocked }
        val visibleJournals = PrivacyGuard.filterJournalsForViewer(state.journals, viewer)
        val lines = buildList<Pair<String, Boolean>> {
            add("Relationship Highlights" to true)
            add("• Start Date: ${state.workspace.relationshipStartDate ?: "Not set"}" to false)
            add("• Chapters Completed: $completedChapters / 50  •  Quiz Answers: ${state.quizAnswers.size}" to false)
            add("• Messages Exchanged: ${state.messages.size}  •  Memories Saved: ${state.memories.size}" to false)
            add("• Mutual Wake Streak: ${state.wakeStreaks.mutualStreak}d (Best ${state.wakeStreaks.mutualBest}d)" to false)
            add("• Shared XP: ${state.workspace.xp}  •  Coins: ${state.workspace.coins}" to false)
            add("" to false)
            add("Shared & Authorized Journals (${visibleJournals.size})" to true)
            visibleJournals.take(8).forEach { j ->
                add("• [${j.authorUsername.displayName}] ${j.title}: ${j.body.take(70)}" to false)
            }
            add("" to false)
            add("Shared Memories (${state.memories.size})" to true)
            state.memories.take(6).forEach { m ->
                add("• ${m.dateKey}: ${m.title} (${m.locationLabel})" to false)
            }
        }

        lines.forEach { (text, isHeading) ->
            if (y > 800f) return@forEach
            if (text.isNotEmpty()) {
                canvas.drawText(text, 40f, y, if (isHeading) headingPaint else bodyPaint)
            }
            y += if (isHeading) 20f else 16f
        }

        doc.finishPage(page)
        return runCatching {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, "i2_universe_summary.pdf")
            FileOutputStream(file).use { out -> doc.writeTo(out) }
            doc.close()
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "I² Universe Couple Summary PDF")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(sendIntent, "Export Couple PDF"))
            true
        }.getOrElse {
            runCatching { doc.close() }
            false
        }
    }

    private fun shareCacheFile(
        context: Context,
        filename: String,
        mimeType: String,
        bytes: ByteArray,
        chooserTitle: String
    ): Boolean {
        return runCatching {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, filename)
            file.writeBytes(bytes)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
            true
        }.getOrDefault(false)
    }
}
