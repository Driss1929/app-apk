package com.aistudio.i2universe.ui.screens

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.i2universe.domain.ChapterProgress
import com.aistudio.i2universe.domain.PartnerUsername
import com.aistudio.i2universe.ui.components.PartnerAvatar
import com.aistudio.i2universe.ui.viewmodel.UniverseUiState
import com.aistudio.i2universe.ui.viewmodel.UniverseViewModel
import java.time.LocalDate

private fun progressFor(uiState: UniverseUiState, n: Int): ChapterProgress =
    uiState.raw.chapterProgress[n] ?: ChapterProgress(chapterNumber = n, isUnlocked = n == 1)

/** The chapter to continue: the first unlocked one without results yet. */
private fun currentChapter(uiState: UniverseUiState): Int? =
    uiState.chapters.map { it.chapterNumber }.firstOrNull { n ->
        val p = progressFor(uiState, n); p.isUnlocked && !p.resultsUnlocked
    }

/** Paired-style "Today": the daily question first, then the challenge and the journey. */
@Composable
fun PlayTodayTab(uiState: UniverseUiState, viewModel: UniverseViewModel, onOpenChapter: (Int) -> Unit) {
    val viewer = uiState.viewer
    val partner = uiState.partner
    val todayKey = LocalDate.now().toString()
    val answers = uiState.raw.dailyAnswers[todayKey].orEmpty()
    val mine = answers[viewer]
    val theirs = answers[partner]
    var draft by remember { mutableStateOf("") }
    val accent = MaterialTheme.colorScheme.primary

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // ---------- Question of the day ----------
        item {
            Surface(shape = MaterialTheme.shapes.extraLarge, color = Color.Transparent) {
                Column(
                    Modifier.fillMaxWidth()
                        .background(Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.78f))))
                        .padding(20.dp)
                ) {
                    Text("TODAY'S QUESTION", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.8f))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        uiState.currentDailyQuestion?.promptEn ?: "No question today.",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        AnswerStatus(viewer, "You", mine != null)
                        AnswerStatus(partner, partner.displayName, theirs != null)
                    }
                }
            }
        }

        item {
            Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when {
                        mine == null -> {
                            OutlinedTextField(
                                draft, { draft = it },
                                placeholder = { Text("Your answer") },
                                minLines = 2,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("daily_answer_input")
                            )
                            Button(
                                onClick = { viewModel.repo.submitDailyAnswer(viewer, todayKey, draft.trim()); draft = "" },
                                enabled = draft.isNotBlank(),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text("Answer") }
                            Text("${partner.displayName}'s answer appears after you both answer.",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        theirs == null -> {
                            AnswerBubble(viewer, "You", mine)
                            Text("Waiting for ${partner.displayName}. Their answer stays hidden until they reply.",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        else -> {
                            AnswerBubble(viewer, "You", mine)
                            AnswerBubble(partner, partner.displayName, theirs)
                        }
                    }
                }
            }
        }

        // ---------- Challenge ----------
        uiState.currentChallenge?.let { ch ->
            item {
                val done = uiState.raw.completedChallenges[ch.challengeKey].orEmpty()
                val mineDone = viewer in done
                Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text("TODAY'S CHALLENGE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        Text(ch.titleEn, style = MaterialTheme.typography.titleMedium)
                        Text(ch.promptEn, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (partner in done) {
                                Text("${partner.displayName} did it ✓", style = MaterialTheme.typography.labelLarge, color = accent, modifier = Modifier.weight(1f))
                            } else Spacer(Modifier.weight(1f))
                            if (mineDone) {
                                OutlinedButton(onClick = { viewModel.repo.toggleChallengeCompletion(viewer, ch.challengeKey) }) { Text("Done ✓") }
                            } else {
                                FilledTonalButton(onClick = { viewModel.repo.toggleChallengeCompletion(viewer, ch.challengeKey) }) { Text("Mark as done") }
                            }
                        }
                    }
                }
            }
        }

        // ---------- Continue the journey ----------
        item {
            val completed = uiState.raw.chapterProgress.values.count { it.resultsUnlocked }
            val current = currentChapter(uiState)
            val meta = uiState.chapters.firstOrNull { it.chapterNumber == current }
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, enabled = current != null) { current?.let(onOpenChapter) }
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { completed / 50f },
                            modifier = Modifier.fillMaxSize(),
                            strokeWidth = 5.dp,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Text("$completed", style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text("CONTINUE YOUR JOURNEY", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            if (meta != null) "Chapter ${meta.chapterNumber}: ${meta.titleEn}" else "All chapters complete",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text("$completed of 50 chapters completed", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun AnswerStatus(user: PartnerUsername, label: String, answered: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.border(2.dp, Color.White.copy(alpha = if (answered) 1f else 0.4f), CircleShape).padding(2.dp)) {
            PartnerAvatar(user = user, size = 30.dp)
        }
        Spacer(Modifier.width(8.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelLarge, color = Color.White)
            Text(if (answered) "Answered ✓" else "Not yet", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
        }
    }
}

@Composable
private fun AnswerBubble(user: PartnerUsername, label: String, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        PartnerAvatar(user = user, size = 32.dp)
        Spacer(Modifier.width(12.dp))
        Column(
            Modifier.clip(RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(text, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/**
 * The 50-chapter journey as a path. Locked chapters stay anonymous: their titles are
 * hidden until both partners unlock them, as the spec requires.
 */
@Composable
fun JourneyPathTab(uiState: UniverseUiState, onOpenChapter: (Int) -> Unit, onOpenFinalReport: () -> Unit) {
    val completed = uiState.raw.chapterProgress.values.count { it.resultsUnlocked }
    val current = currentChapter(uiState)
    val accent = MaterialTheme.colorScheme.primary
    val myDoneOf = { p: ChapterProgress -> if (uiState.viewer == PartnerUsername.IDRISS) p.idrissCompleted else p.imaneCompleted }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Your journey", style = MaterialTheme.typography.titleLarge)
                            Text("$completed of 50 chapters · new chapters unlock when you both finish",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = onOpenFinalReport, modifier = Modifier.testTag("open_final_report_btn")) { Text("Report") }
                    }
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { completed / 50f },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }
        item {
            GroupedCard {
                uiState.chapters.forEachIndexed { i, ch ->
                    val p = progressFor(uiState, ch.chapterNumber)
                    val isCurrent = ch.chapterNumber == current
                    val mineDone = myDoneOf(p)
                    if (i > 0) RowDivider()
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable(role = Role.Button, enabled = p.isUnlocked) { onOpenChapter(ch.chapterNumber) }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("open_chapter_${ch.chapterNumber}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(34.dp).clip(CircleShape)
                                .background(
                                    when {
                                        p.resultsUnlocked -> accent
                                        p.isUnlocked -> MaterialTheme.colorScheme.primaryContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    }
                                )
                                .then(if (isCurrent) Modifier.border(2.dp, accent, CircleShape) else Modifier),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                p.resultsUnlocked -> Icon(Icons.Filled.Check, contentDescription = "Completed", tint = Color.White, modifier = Modifier.size(18.dp))
                                p.isUnlocked -> Text("${ch.chapterNumber}", style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.Bold)
                                else -> Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            if (p.isUnlocked) {
                                Text(ch.titleEn, style = MaterialTheme.typography.bodyLarge, fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal)
                                Text(
                                    when {
                                        p.resultsUnlocked -> "Comparison ready"
                                        mineDone -> "Waiting for ${uiState.partner.displayName}"
                                        else -> ch.subtitleEn
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (mineDone && !p.resultsUnlocked) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            } else {
                                Text("Chapter ${ch.chapterNumber}", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Locked", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (p.isUnlocked) Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
