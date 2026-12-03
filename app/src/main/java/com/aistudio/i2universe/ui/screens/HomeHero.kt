package com.aistudio.i2universe.ui.screens

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.i2universe.R
import com.aistudio.i2universe.domain.ConsentSettings
import com.aistudio.i2universe.domain.PartnerPresenceState
import com.aistudio.i2universe.domain.RelationshipMilestones
import com.aistudio.i2universe.ui.components.PartnerAvatar
import com.aistudio.i2universe.ui.components.SyncedImage
import com.aistudio.i2universe.ui.viewmodel.UniverseUiState
import com.aistudio.i2universe.ui.viewmodel.UniverseViewModel
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private data class LoveButton(val id: String, val label: String, val emoji: String)

private val loveButtons = listOf(
    LoveButton("missed", "Miss you", "🥺"),
    LoveButton("hug", "Hug", "🫂"),
    LoveButton("kiss", "Kiss", "💋"),
    LoveButton("thinking", "Thinking of you", "💭")
)

/**
 * Between-style home header: cover photo, both avatars joined by a heart, a personal
 * greeting, the days-together count, the next milestone, the partner's shared status,
 * and one-tap love buttons.
 */
@Composable
fun CoupleHero(
    uiState: UniverseUiState,
    viewModel: UniverseViewModel,
    calendarLine: String,
    onPickPhoto: () -> Unit,
    onEditDates: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val raw = uiState.raw
    val ws = raw.workspace
    val viewer = uiState.viewer
    val partner = uiState.partner
    val today = LocalDate.now()
    val start = ws.relationshipStartDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val days = RelationshipMilestones.daysTogether(start, today)
    val milestone = RelationshipMilestones.nextMilestone(start, today)
    val partnerPresence = raw.presence[partner] ?: PartnerPresenceState(partner)
    val partnerConsent = raw.consents[partner] ?: ConsentSettings()
    val accent = MaterialTheme.colorScheme.primary

    Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.extraLarge, modifier = Modifier.fillMaxWidth()) {
        Column {
            // Cover banner with avatars overlapping its bottom edge
            Box(Modifier.fillMaxWidth().height(196.dp)) {
                Box(Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))) {
                    if (!ws.couplePhotoUri.isNullOrBlank()) {
                        SyncedImage(ws.couplePhotoUri, "Couple cover photo", Modifier.fillMaxSize(), ContentScale.Crop) { viewModel.ensurePhoto(context, it) }
                    } else {
                        Image(painterResource(R.drawable.hero_couple_sanctuary), "Cover photo", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.05f), Color.Black.copy(alpha = 0.35f)))))
                    Row(Modifier.align(Alignment.TopEnd).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassIcon(Icons.Filled.AddPhotoAlternate, "Change cover photo", onPickPhoto)
                        GlassIcon(Icons.Filled.EditCalendar, "Edit relationship dates", onEditDates, Modifier.testTag("edit_dates_btn"))
                    }
                }
                Row(Modifier.align(Alignment.BottomCenter), verticalAlignment = Alignment.CenterVertically) {
                    RingedAvatar { PartnerAvatar(user = viewer, size = 68.dp) }
                    Box(
                        Modifier.padding(horizontal = 8.dp).size(34.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Filled.Favorite, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp)) }
                    RingedAvatar { PartnerAvatar(user = partner, size = 68.dp) }
                }
            }

            Column(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "${RelationshipMilestones.greeting(LocalTime.now().hour)}, ${viewer.displayName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(ws.coupleNickname, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                if (days != null && start != null) {
                    Text("$days", fontSize = 48.sp, fontWeight = FontWeight.Bold, color = accent, lineHeight = 52.sp)
                    Text(
                        "days together · since ${start.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    FilledTonalButton(onClick = onEditDates) { Text("Set the day your story began") }
                }
                milestone?.let { m ->
                    Spacer(Modifier.height(12.dp))
                    Text(
                        if (m.daysUntil == 0L) "${m.emoji} ${m.label} is today" else "${m.emoji} ${m.label} in ${m.daysUntil} day${if (m.daysUntil == 1L) "" else "s"}",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                // Partner status, only what they chose to share
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    PartnerAvatar(user = partner, size = 36.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        if (partnerConsent.moodVisibility) {
                            val mood = partnerPresence.moods.firstOrNull()?.let { RelationshipMilestones.moodDisplay[it] }
                            Text(
                                listOfNotNull(
                                    mood?.let { "${it.first} ${it.second}" },
                                    partnerPresence.availability.takeIf { it.isNotBlank() }?.replace('_', ' ')?.replaceFirstChar { it.uppercase() }
                                )
                                    .joinToString(" · ").ifBlank { "No mood shared yet" },
                                style = MaterialTheme.typography.titleSmall
                            )
                            if (partnerPresence.note.isNotBlank()) {
                                Text("“${partnerPresence.note}”", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                            }
                        } else {
                            Text("${partner.displayName} keeps their mood private", style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                // One-tap love buttons
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    loveButtons.forEach { b ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clip(RoundedCornerShape(14.dp))
                                .clickable(role = Role.Button) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.repo.sendAffection(viewer, b.id, b.label, b.emoji)
                                    viewModel.showBanner("${b.emoji} Sent “${b.label}” to ${partner.displayName}")
                                }
                                .padding(horizontal = 8.dp, vertical = 8.dp)
                                .testTag("hero_love_${b.id}")
                        ) {
                            Box(
                                Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) { Text(b.emoji, fontSize = 24.sp) }
                            Spacer(Modifier.height(4.dp))
                            Text(b.label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(calendarLine, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun RingedAvatar(content: @Composable () -> Unit) {
    Box(Modifier.border(3.dp, MaterialTheme.colorScheme.surface, CircleShape).padding(4.dp)) { content() }
}

@Composable
private fun GlassIcon(icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.size(48.dp).clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, tint = Color.White, modifier = Modifier.size(18.dp))
        }
    }
}
