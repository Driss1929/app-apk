package com.aistudio.i2universe.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aistudio.i2universe.domain.PartnerUsername
import com.aistudio.i2universe.domain.WakeAlarmEvent
import com.aistudio.i2universe.domain.WakeStreakStats
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WakeAlarmStudioCard(
    viewer: PartnerUsername,
    partner: PartnerUsername,
    streaks: WakeStreakStats,
    alarms: List<WakeAlarmEvent>,
    onSendWakeAlarm: (eventType: String, targetTime: String, tone: String, note: String) -> Unit,
    onCheckInMorningWake: () -> Unit,
    onSnooze: (Long) -> Unit,
    onAcknowledge: (Long) -> Unit
) {
    var mode by remember { mutableStateOf("wake_request") }
    var targetTime by remember { mutableStateOf("07:30") }
    var ringTone by remember { mutableStateOf("Warm Sunrise") }
    var note by remember { mutableStateOf("") }
    var showConfirmEmergency by remember { mutableStateOf(false) }

    val timePresets = listOf("06:00", "06:30", "07:00", "07:30", "08:00", "09:00")
    val tonePresets = listOf("Warm Sunrise", "Gentle Adhan", "Acoustic Tea", "Urgent Siren")
    val todayKey = LocalDate.now().toString()
    val viewerWokeToday = if (viewer == PartnerUsername.IDRISS) streaks.idrissLastDateKey == todayKey
    else streaks.imaneLastDateKey == todayKey

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Wake Requests & Streaks", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("${streaks.mutualStreak}d", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
            }

            // Wake Streaks Summary Row
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StreakMiniBox(
                    label = "Idriss",
                    value = "${streaks.idrissStreak}d",
                    best = "Best ${streaks.idrissBest}d",
                    doneToday = streaks.idrissLastDateKey == todayKey,
                    modifier = Modifier.weight(1f)
                )
                StreakMiniBox(
                    label = "Imane",
                    value = "${streaks.imaneStreak}d",
                    best = "Best ${streaks.imaneBest}d",
                    doneToday = streaks.imaneLastDateKey == todayKey,
                    modifier = Modifier.weight(1f)
                )
                StreakMiniBox(
                    label = "Mutual",
                    value = "${streaks.mutualStreak}d",
                    best = "Best ${streaks.mutualBest}d",
                    doneToday = streaks.lastMutualDateKey == todayKey,
                    modifier = Modifier.weight(1f)
                )
            }

            // 7-Day Streak Check-In Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Last 7 Days", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (offset in 6 downTo 0) {
                        val d = LocalDate.now().minusDays(offset.toLong()).toString()
                        val checked = streaks.historyLog.any { it.startsWith("$d|${viewer.id}") }
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .background(
                                    if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (checked) "✓" else "·",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (checked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Quick Morning Check-In
            Button(
                onClick = onCheckInMorningWake,
                enabled = !viewerWokeToday,
                modifier = Modifier.fillMaxWidth().testTag("wake_morning_checkin_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (viewerWokeToday) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    if (viewerWokeToday) Icons.Filled.CheckCircle else Icons.Filled.WbSunny,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(if (viewerWokeToday) "Checked in awake today ✓" else "I'm Awake! Log Morning Streak (+XP)")
            }

            // Send Wake Request / Emergency Alarm Composer
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = mode == "wake_request",
                    onClick = { mode = "wake_request" },
                    label = { Text("⏰ Wake Request") }
                )
                FilterChip(
                    selected = mode == "emergency_alarm",
                    onClick = { mode = "emergency_alarm" },
                    label = { Text("🚨 Emergency Alarm") }
                )
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                timePresets.forEach { t ->
                    FilterChip(
                        selected = targetTime == t,
                        onClick = { targetTime = t },
                        label = { Text(t) }
                    )
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tonePresets.forEach { tone ->
                    FilterChip(
                        selected = ringTone == tone,
                        onClick = { ringTone = tone },
                        label = { Text(tone) }
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(300) },
                label = { Text("Morning message for ${partner.displayName}") },
                placeholder = { Text("Sabah el kheir! Time for coffee ☕") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 2
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        onSendWakeAlarm("wake_request", targetTime, ringTone, note)
                        note = ""
                    },
                    modifier = Modifier.weight(1f).testTag("send_wake_request_btn")
                ) {
                    Text("Send Wake Ping")
                }
                Button(
                    onClick = { showConfirmEmergency = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f).testTag("trigger_emergency_alarm_btn")
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Emergency Ring")
                }
            }

            if (showConfirmEmergency) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Trigger loud Emergency Alarm on ${partner.displayName}'s screen?",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onSendWakeAlarm("emergency_alarm", "NOW", "Urgent Siren", note)
                                    note = ""
                                    showConfirmEmergency = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text("Confirm Alarm")
                            }
                            TextButton(onClick = { showConfirmEmergency = false }) { Text("Cancel") }
                        }
                    }
                }
            }

            // Recent Wake Requests & Alarms
            if (alarms.isNotEmpty()) {
                Text("Recent Wake Alerts", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                alarms.take(4).forEach { a ->
                    val isUrgent = a.eventType == "emergency_alarm"
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isUrgent && a.status in listOf("pending", "snoozed"))
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    "${if (isUrgent) "🚨" else "⏰"} ${a.senderUsername.displayName} → ${a.targetUsername.displayName} (${a.targetTime})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(a.status.uppercase(), style = MaterialTheme.typography.labelSmall)
                            }
                            Text(a.note, style = MaterialTheme.typography.bodySmall)
                            if (a.targetUsername == viewer && a.status in listOf("pending", "snoozed")) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { onAcknowledge(a.id) }, modifier = Modifier.height(34.dp)) {
                                        Text("I'm Awake!", style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(onClick = { onSnooze(a.id) }, modifier = Modifier.height(34.dp)) {
                                        Text("Snooze", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreakMiniBox(
    label: String,
    value: String,
    best: String,
    doneToday: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (doneToday) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(best, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun EmergencyAlarmOverlay(
    alarm: WakeAlarmEvent,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    onAcknowledge: () -> Unit,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isEmergency = alarm.eventType == "emergency_alarm"
    val ringController = remember(context) { AlarmRingController(context) }

    DisposableEffect(alarm.id, alarm.status, soundEnabled, hapticsEnabled) {
        ringController.startRinging(urgent = isEmergency, soundEnabled = soundEnabled, hapticsEnabled = hapticsEnabled)
        onDispose { ringController.stopRinging() }
    }

    val pulse by rememberInfiniteTransition(label = "alarm_pulse").animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "pulse"
    )

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isEmergency) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .scale(pulse)
                        .background(
                            if (isEmergency) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isEmergency) Icons.Filled.NotificationsActive else Icons.Filled.Alarm,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Text(
                    text = if (isEmergency) "🚨 Emergency Wake Alarm!" else "⏰ Wake-Me-Up Request",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "From ${alarm.senderUsername.displayName} · ${alarm.targetTime} (${alarm.ringToneLabel})",
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    text = alarm.note,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
                if (alarm.snoozeCount > 0) {
                    Text(
                        "Snoozed ${alarm.snoozeCount}×",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = {
                        ringController.stopRinging()
                        onAcknowledge()
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("alarm_acknowledge_btn")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("I'm Awake! (+Wake Streak)", fontWeight = FontWeight.Bold)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            ringController.stopRinging()
                            onSnooze()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Snooze, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Snooze 5m")
                    }
                    TextButton(
                        onClick = {
                            ringController.stopRinging()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Dismiss")
                    }
                }
            }
        }
    }
}
