package com.aistudio.i2universe.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.aistudio.i2universe.domain.*
import com.aistudio.i2universe.firebase.signOutFromUniverse
import com.aistudio.i2universe.ui.components.NotificationHelper
import com.aistudio.i2universe.ui.components.PillBadge
import com.aistudio.i2universe.ui.components.QrAndExportHelper
import com.aistudio.i2universe.ui.components.SectionHeader
import com.aistudio.i2universe.ui.components.SubTabStrip
import com.aistudio.i2universe.ui.components.WarmElevatedCard
import com.aistudio.i2universe.ui.components.canUseBiometrics
import com.aistudio.i2universe.ui.viewmodel.CloudSyncStatus
import com.aistudio.i2universe.ui.viewmodel.UniverseUiState
import com.aistudio.i2universe.ui.viewmodel.UniverseViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun ProfileCareScreen(
    uiState: UniverseUiState,
    viewModel: UniverseViewModel
) {
    var subTab by remember { mutableStateOf("cycle") }
    val signOutContext = androidx.compose.ui.platform.LocalContext.current
    val signOutScope = androidx.compose.runtime.rememberCoroutineScope()
    val signOutCredentials = androidx.compose.runtime.remember(signOutContext) {
        androidx.credentials.CredentialManager.create(signOutContext)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.End
        ) {
            OutlinedButton(
                onClick = { signOutFromUniverse(signOutCredentials, signOutScope) },
                modifier = Modifier.testTag("profile_sign_out_btn")
            ) { Text("Sign out") }
        }
        SubTabStrip(
            tabs = listOf(
                "cycle" to "Cycle & Care",
                "consent" to "Consent Matrix",
                "profile" to "Themes & Stats",
                "wellness" to "Habits & Support",
                "audit" to "Audit & Backup"
            ),
            selectedKey = subTab,
            onSelect = { subTab = it },
            modifier = Modifier.padding(vertical = 8.dp)
        )

        when (subTab) {
            "cycle" -> CycleCareTab(uiState, viewModel)
            "consent" -> ConsentMatrixTab(uiState, viewModel)
            "profile" -> ThemesStatsTab(uiState, viewModel)
            "wellness" -> WellnessEmergencySupportTab(uiState, viewModel)
            "audit" -> AuditAndBackupTab(uiState, viewModel)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CycleCareTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    val isImane = uiState.viewer == PartnerUsername.IMANE
    // Period form (also used to correct a past entry when editingId is set)
    var editingId by remember { mutableStateOf<Long?>(null) }
    var startDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var endDate by remember { mutableStateOf("") }
    var flow by remember { mutableStateOf("medium") }
    var periodNotes by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<CyclePeriodLog?>(null) }
    // Daily comfort log
    var pain by remember { mutableFloatStateOf(2f) }
    var energy by remember { mutableFloatStateOf(3f) }
    var sleepHours by remember { mutableFloatStateOf(7.5f) }
    var water by remember { mutableFloatStateOf(6f) }
    var selectedSymptoms by remember { mutableStateOf(setOf<String>()) }
    var customSymptom by remember { mutableStateOf("") }
    var supportReq by remember { mutableStateOf("") }
    var privateNote by remember { mutableStateOf("") }
    var calendarMonth by remember { mutableStateOf(java.time.YearMonth.now()) }

    fun resetPeriodForm() {
        editingId = null
        startDate = LocalDate.now().toString()
        endDate = ""
        flow = "medium"
        periodNotes = ""
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (isImane) {
            val ins = uiState.imaneCycleInsights
            val periods = uiState.raw.cyclePeriods
            val wellness = uiState.raw.cycleWellness
            item {
                WarmElevatedCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                    SectionHeader("Imane's Private Cycle Sanctuary", "100% private to you unless explicitly toggled in Consent Matrix")
                    Spacer(Modifier.height(6.dp))
                    if (ins.hasEnoughData) {
                        if (ins.daysLate > 0) {
                            Text(
                                "Your period estimate passed ${ins.daysLate} day${if (ins.daysLate == 1) "" else "s"} ago. Cycles vary; log the start date when it comes.",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Text("Estimated phase: ${ins.estimatedPhase.replace('_', ' ')} (day ${ins.cycleDay})", fontWeight = FontWeight.Bold)
                        }
                        Text("Next period estimate: ${ins.estimatedNextPeriodStart} (±${ins.uncertaintyDays} days)", style = MaterialTheme.typography.bodyMedium)
                        if (ins.fertileWindowStart != null && ins.fertileWindowEnd != null) {
                            Text("Estimated fertile window: ${ins.fertileWindowStart} to ${ins.fertileWindowEnd}", style = MaterialTheme.typography.bodyMedium)
                        }
                        if (ins.upcomingPeriodStarts.size > 1) {
                            Text("Later estimates: ${ins.upcomingPeriodStarts.drop(1).joinToString(" · ")}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (ins.isIrregular) {
                            Text("Your recent cycles vary by more than a week, so the estimate window is wider.", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            "Based on ${ins.loggedCyclesCount} logged period${if (ins.loggedCyclesCount == 1) "" else "s"} · typical cycle ${ins.averageCycleLength} days · period ${ins.averagePeriodLength} days",
                            style = MaterialTheme.typography.labelSmall
                        )
                    } else {
                        Text("Log at least 1 period start date to unlock non-medical estimates.", style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(ins.disclaimer, style = MaterialTheme.typography.labelSmall)
                }
            }
            item {
                WarmElevatedCard {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = { calendarMonth = calendarMonth.minusMonths(1) }) { Text("‹") }
                        Text(
                            "${calendarMonth.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault())} ${calendarMonth.year}",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        TextButton(onClick = { calendarMonth = calendarMonth.plusMonths(1) }) { Text("›") }
                    }
                    CycleCalendarGrid(
                        month = calendarMonth,
                        markers = CycleEngine.computeMonthlyCalendar(calendarMonth, periods, wellness, ins)
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CalendarLegend(MaterialTheme.colorScheme.primary, "Period")
                        CalendarLegend(MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), "Estimated period")
                        CalendarLegend(MaterialTheme.colorScheme.tertiaryContainer, "Fertile window (est.)")
                        CalendarLegend(MaterialTheme.colorScheme.secondary, "Comfort log")
                    }
                }
            }
            item {
                WarmElevatedCard {
                    SectionHeader(if (editingId == null) "Log Period Dates" else "Correct Past Period")
                    OutlinedTextField(startDate, { startDate = it }, label = { Text("Start date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(endDate, { endDate = it }, label = { Text("End date (optional, leave empty if ongoing)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    Text("Flow", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("spotting", "light", "medium", "heavy").forEach { f ->
                            FilterChip(selected = flow == f, onClick = { flow = f }, label = { Text(f) })
                        }
                    }
                    OutlinedTextField(periodNotes, { periodNotes = it }, label = { Text("Private notes (optional)") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val start = runCatching { LocalDate.parse(startDate.trim()) }.getOrNull()
                            val end = endDate.trim().takeIf { it.isNotEmpty() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                            when {
                                start == null -> viewModel.showBanner("Use the date format YYYY-MM-DD, e.g. ${LocalDate.now()}.")
                                start.isAfter(LocalDate.now()) -> viewModel.showBanner("The start date can't be in the future.")
                                endDate.isNotBlank() && end == null -> viewModel.showBanner("Use the date format YYYY-MM-DD for the end date.")
                                end != null && end.isBefore(start) -> viewModel.showBanner("The end date must be on or after the start date.")
                                else -> {
                                    val id = editingId
                                    if (id == null) {
                                        viewModel.repo.logCyclePeriod(start.toString(), end?.toString(), flow, periodNotes)
                                        viewModel.showBanner("Period saved privately.")
                                    } else {
                                        viewModel.repo.updateCyclePeriod(id, start.toString(), end?.toString(), flow, periodNotes)
                                        viewModel.showBanner("Period corrected.")
                                    }
                                    resetPeriodForm()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("cycle_save_period_btn")
                    ) { Text(if (editingId == null) "Save Period Log" else "Save Correction") }
                    if (editingId != null) {
                        TextButton(onClick = { resetPeriodForm() }, modifier = Modifier.fillMaxWidth()) { Text("Cancel editing") }
                    }
                }
            }
            if (periods.isNotEmpty()) {
                item { SectionHeader("Period History (${periods.size})", "Tap edit to correct a date") }
                items(periods.sortedByDescending { it.startDate }, key = { it.id }) { p ->
                    WarmElevatedCard {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.weight(1f)) {
                                Text("${p.startDate} → ${p.endDate ?: "ongoing"}", fontWeight = FontWeight.SemiBold)
                                Text(
                                    listOf(p.flow, p.notes).filter { it.isNotBlank() }.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            TextButton(onClick = {
                                editingId = p.id
                                startDate = p.startDate
                                endDate = p.endDate ?: ""
                                flow = p.flow
                                periodNotes = p.notes
                            }) { Text("Edit") }
                            IconButton(onClick = { pendingDelete = p }) {
                                Icon(Icons.Filled.DeleteForever, contentDescription = "Delete period starting ${p.startDate}")
                            }
                        }
                    }
                }
            }
            item {
                WarmElevatedCard {
                    SectionHeader("Log Daily Comfort & Support Note", "For today, ${LocalDate.now()}")
                    Text("Discomfort: ${pain.toInt()} / 5")
                    Slider(pain, { pain = it }, valueRange = 1f..5f, steps = 3)
                    Text("Energy: ${energy.toInt()} / 5")
                    Slider(energy, { energy = it }, valueRange = 1f..5f, steps = 3)
                    Text("Sleep: ${"%.1f".format(sleepHours)} h")
                    Slider(sleepHours, { sleepHours = it }, valueRange = 0f..12f, steps = 23)
                    Text("Water: ${water.toInt()} glasses")
                    Slider(water, { water = it }, valueRange = 0f..12f, steps = 11)
                    Text("Symptoms (optional)", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CycleEngine.allSymptomOptions.forEach { (key, label) ->
                            FilterChip(
                                selected = key in selectedSymptoms,
                                onClick = {
                                    selectedSymptoms = if (key in selectedSymptoms) selectedSymptoms - key else selectedSymptoms + key
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                    OutlinedTextField(customSymptom, { customSymptom = it }, label = { Text("Other symptom (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(supportReq, { supportReq = it }, label = { Text("Optional support request for Idriss") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(privateNote, { privateNote = it }, label = { Text("Strictly private wellness note") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val symptoms = selectedSymptoms.toList() +
                                listOfNotNull(customSymptom.trim().takeIf { it.isNotEmpty() }?.let { CycleEngine.CUSTOM_SYMPTOM_PREFIX + it })
                            viewModel.repo.logCycleWellness(
                                pain.toInt(), energy.toInt(), (sleepHours * 2).roundToInt() / 2.0,
                                water.toInt(), symptoms, supportReq, privateNote
                            )
                            selectedSymptoms = emptySet(); customSymptom = ""; supportReq = ""; privateNote = ""
                            viewModel.showBanner("Comfort log saved privately.")
                        },
                        modifier = Modifier.fillMaxWidth().testTag("cycle_save_comfort_btn")
                    ) { Text("Save Comfort Log") }
                }
            }
            if (periods.isNotEmpty() || wellness.isNotEmpty()) {
                item {
                    val summary = CycleEngine.computeYearSummary(periods, wellness)
                    WarmElevatedCard {
                        SectionHeader("Your Summary", "From everything you've logged")
                        Text("Periods logged: ${summary.totalPeriods}")
                        if (summary.shortestCycleDays != null && summary.longestCycleDays != null) {
                            Text("Cycle length range: ${summary.shortestCycleDays}–${summary.longestCycleDays} days")
                        }
                        summary.averagePeriodDays?.let { Text("Average period: $it days") }
                        summary.averageDiscomfort?.let { Text("Average discomfort: ${"%.1f".format(it)} / 5") }
                        summary.averageEnergy?.let { Text("Average energy: ${"%.1f".format(it)} / 5") }
                        if (summary.topSymptoms.isNotEmpty()) {
                            Text("Most logged symptoms: " + summary.topSymptoms.joinToString { (k, n) -> "${CycleEngine.symptomLabel(k)} ($n)" })
                        }
                    }
                }
            }
        } else {
            val view = uiState.idrissCycleView
            item {
                WarmElevatedCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                    SectionHeader("Partner Care & Cycle Summary", "Filtered strictly by Imane's Consent Matrix")
                    Spacer(Modifier.height(8.dp))
                    if (!view.sharedAny) {
                        Text("Imane currently keeps all cycle details private. Ask warmly how her day is going instead!", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        view.estimatedPhase?.let { Text("Shared Phase: ${it.replace('_', ' ')}", fontWeight = FontWeight.Bold) }
                        view.estimatedNextPeriodStart?.let { Text("Next Estimated Window: $it (±${view.uncertaintyDays ?: 3} days)") }
                        view.supportRequest?.let { Text("Support Request: $it", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) }
                        view.sharedSymptoms?.takeIf { it.isNotEmpty() }?.let { s ->
                            Text("Shared today: " + s.joinToString { CycleEngine.symptomLabel(it) }, style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(Modifier.height(6.dp))
                        view.supportiveTips.forEach { tip -> Text("• $tip", style = MaterialTheme.typography.bodySmall) }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(view.disclaimer, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }

    pendingDelete?.let { p ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete this period?") },
            text = { Text("The period starting ${p.startDate} will be removed permanently and estimates will be recalculated.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.repo.deleteCyclePeriod(p.id)
                    if (editingId == p.id) resetPeriodForm()
                    pendingDelete = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }
}

/** Month grid starting on Monday; logged days are solid, estimates are tinted. */
@Composable
private fun CycleCalendarGrid(month: java.time.YearMonth, markers: List<CycleEngine.CycleDayMarker>) {
    val today = LocalDate.now()
    val leadingBlanks = month.atDay(1).dayOfWeek.value - 1
    val cells: List<CycleEngine.CycleDayMarker?> = List(leadingBlanks) { null } + markers
    Row(Modifier.fillMaxWidth()) {
        listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
            Text(
                d,
                style = MaterialTheme.typography.labelSmall,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
    }
    cells.chunked(7).forEach { week ->
        Row(Modifier.fillMaxWidth()) {
            week.forEach { m ->
                if (m == null) {
                    Spacer(Modifier.weight(1f).aspectRatio(1f))
                } else {
                    val bg = when {
                        m.isPeriod -> MaterialTheme.colorScheme.primary
                        m.isPredictedPeriod -> MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                        m.isFertileWindow -> MaterialTheme.colorScheme.tertiaryContainer
                        else -> Color.Transparent
                    }
                    val fg = if (m.isPeriod) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(bg)
                            .then(
                                if (m.date == today) Modifier.border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                else Modifier
                            )
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${m.date.dayOfMonth}", color = fg, style = MaterialTheme.typography.bodySmall)
                            if (m.hasWellness) {
                                Box(Modifier.size(4.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary))
                            }
                        }
                    }
                }
            }
            repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun CalendarLegend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun ConsentMatrixTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    val viewer = uiState.viewer
    val consent = uiState.raw.consents[viewer] ?: ConsentSettings()
    val scope = rememberCoroutineScope()

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            WarmElevatedCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("${viewer.displayName}'s Opt-In Privacy Matrix", style = MaterialTheme.typography.titleMedium)
                }
                Text("Sensitive permissions default to OFF. Changes take effect immediately and are audit-logged.", style = MaterialTheme.typography.bodySmall)
            }
        }

        val rows = buildList {
            add(Triple("GPS Distance Sharing", consent.gpsDistance) { v: Boolean -> consent.copy(gpsDistance = v) })
            add(Triple("GPS Map Pin Sharing", consent.gpsMap) { v: Boolean -> consent.copy(gpsMap = v) })
            add(Triple("Mood & Energy Visibility", consent.moodVisibility) { v: Boolean -> consent.copy(moodVisibility = v) })
            add(Triple("Availability Status Visibility", consent.availabilityVisibility) { v: Boolean -> consent.copy(availabilityVisibility = v) })
            add(Triple("Chat Read Receipts", consent.readReceipts) { v: Boolean -> consent.copy(readReceipts = v) })
            add(Triple("Emergency Card Visible to Partner", consent.emergencyCardVisible) { v: Boolean -> consent.copy(emergencyCardVisible = v) })
            add(Triple("Optional Gemini AI Assistant", consent.aiAssistant) { v: Boolean -> consent.copy(aiAssistant = v) })
            if (viewer == PartnerUsername.IMANE) {
                add(Triple("Share Cycle Phase with Idriss", consent.cyclePhase) { v: Boolean -> consent.copy(cyclePhase = v) })
                add(Triple("Share Next Window Estimate", consent.cycleNextPeriod) { v: Boolean -> consent.copy(cycleNextPeriod = v) })
                add(Triple("Share Daily Comfort & Energy", consent.cycleWellness) { v: Boolean -> consent.copy(cycleWellness = v) })
                add(Triple("Share Logged Symptoms", consent.cycleSymptoms) { v: Boolean -> consent.copy(cycleSymptoms = v) })
                add(Triple("Share Support Requests", consent.cycleSupport) { v: Boolean -> consent.copy(cycleSupport = v) })
            }
        }

        items(rows) { (label, currentVal, updater) ->
            WarmElevatedCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(
                        checked = currentVal,
                        onCheckedChange = { newVal ->
                            viewModel.repo.updateConsent(viewer, updater(newVal), "$label -> $newVal")
                            if (label == "Optional Gemini AI Assistant") {
                                scope.launch {
                                    viewModel.cloudRepo.updateUserSettings(aiConsentEnabled = newVal)
                                }
                            }
                        },
                        modifier = Modifier.testTag("consent_switch_${label.lowercase().replace(' ', '_')}")
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemesStatsTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    val viewer = uiState.viewer
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            WarmElevatedCard {
                SectionHeader("7 Theme Presets", "Personalized per account (${viewer.displayName})")
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(ThemePreset.entries) { preset ->
                        val active = uiState.themePreset == preset
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable {
                            viewModel.repo.setThemePreset(viewer, preset)
                        }) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color(preset.swatchHex))
                                    .border(if (active) 3.dp else 1.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            )
                            Text(preset.label.split(' ').first(), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Reduced Motion (calm animations)")
                    Switch(checked = uiState.raw.workspace.reducedMotion, onCheckedChange = { viewModel.repo.setReducedMotion(it) })
                }
                Spacer(Modifier.height(10.dp))
                Text("Typography Style (${uiState.fontPreset.label})", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FontPreset.entries) { fp ->
                        FilterChip(
                            selected = uiState.fontPreset == fp,
                            onClick = { viewModel.repo.setFontPreset(viewer, fp) },
                            label = { Text(fp.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        item {
            val ws = uiState.raw.workspace
            val moduleLabels = mapOf(
                "clocks" to "Dual Clocks & Sky",
                "quick_bar" to "Search / AI / Calm Bar",
                "wake_studio" to "Wake Alarms & Streaks",
                "mood_affection" to "Mood & Affection Pings",
                "live_widget" to "Live Widget Studio",
                "journey" to "50-Chapter Adventure",
                "distance_checkin" to "GPS Distance & Check-Ins"
            )
            WarmElevatedCard {
                SectionHeader("Customize Home Dashboard", "Show, hide, or reorder home sections")
                Spacer(Modifier.height(6.dp))
                ws.dashboardOrder.forEachIndexed { idx, modId ->
                    val visible = modId !in ws.hiddenDashboardModules
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Checkbox(
                                checked = visible,
                                onCheckedChange = { viewModel.repo.toggleDashboardModule(modId) }
                            )
                            Text(moduleLabels[modId] ?: modId, style = MaterialTheme.typography.bodySmall)
                        }
                        Row {
                            IconButton(
                                onClick = { viewModel.repo.moveDashboardModule(modId, -1) },
                                enabled = idx > 0,
                                modifier = Modifier.size(32.dp)
                            ) { Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(16.dp)) }
                            IconButton(
                                onClick = { viewModel.repo.moveDashboardModule(modId, 1) },
                                enabled = idx < ws.dashboardOrder.lastIndex,
                                modifier = Modifier.size(32.dp)
                            ) { Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(16.dp)) }
                        }
                    }
                }
            }
        }

        item {
            WarmElevatedCard {
                SectionHeader("Experience Mode", "Choose how clean or deep the tabs appear")
                Spacer(Modifier.height(8.dp))
                ExperienceMode.entries.forEach { mode ->
                    val selected = uiState.experienceMode == mode
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { viewModel.repo.setExperienceMode(viewer, mode) }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected, onClick = { viewModel.repo.setExperienceMode(viewer, mode) })
                        Column {
                            Text(mode.label, fontWeight = FontWeight.SemiBold)
                            Text(mode.description, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        item {
            val ws = uiState.raw.workspace
            val context = LocalContext.current
            val bioSupported = remember(context) { canUseBiometrics(context) }
            var newAppPin by remember { mutableStateOf("") }
            var notifGranted by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }
            val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
                notifGranted = ok
                if (ok) viewModel.showBanner("Android notifications enabled.")
            }

            WarmElevatedCard {
                SectionHeader("Accessibility, Notifications & Lock", "Typography scale, FLAG_SECURE, haptics & PIN/Biometrics")
                Spacer(Modifier.height(8.dp))
                Text("Text Scale: ${(ws.fontScale * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = ws.fontScale,
                    onValueChange = { viewModel.repo.updateAccessibilityPrefs(fontScale = it) },
                    valueRange = 0.85f..1.35f
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Alarm & UI Sound Effects")
                    Switch(checked = ws.soundEffectsEnabled, onCheckedChange = { viewModel.repo.updateAccessibilityPrefs(soundEffects = it) })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Haptic Feedback & Heartbeat")
                    Switch(checked = ws.hapticsEnabled, onCheckedChange = { viewModel.repo.updateAccessibilityPrefs(haptics = it) })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Block Screenshots & App Preview")
                    Switch(
                        checked = ws.screenCaptureRestricted,
                        onCheckedChange = { viewModel.repo.updateAccessibilityPrefs(screenCaptureRestricted = it) },
                        modifier = Modifier.testTag("flag_secure_switch")
                    )
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted) {
                    Spacer(Modifier.height(6.dp))
                    FilledTonalButton(
                        onClick = { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Allow System Notifications")
                    }
                }
                if (bioSupported) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Require Biometric / Device Unlock")
                        Switch(checked = ws.biometricLockEnabled, onCheckedChange = { viewModel.repo.updateAccessibilityPrefs(biometricLock = it) })
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newAppPin,
                        onValueChange = { newAppPin = it.filter { ch -> ch.isDigit() }.take(8) },
                        label = { Text(if (ws.appLockPin.isNullOrBlank()) "Set App Lock PIN (4-8 digits)" else "PIN active (${ws.appLockPin.length} digits)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            viewModel.repo.updateAccessibilityPrefs(appLockPin = newAppPin)
                            newAppPin = ""
                            viewModel.showBanner("App Lock PIN configured.")
                        },
                        enabled = newAppPin.length >= 4
                    ) { Text("Set") }
                }
                if (!ws.appLockPin.isNullOrBlank()) {
                    TextButton(onClick = { viewModel.repo.updateAccessibilityPrefs(clearAppLockPin = true) }) {
                        Text("Remove App Lock PIN", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        item { SectionHeader("Achievements", "${uiState.unlockedAchievementKeys.size} / ${uiState.extras?.achievements?.size ?: 0} unlocked") }
        items(uiState.extras?.achievements.orEmpty(), key = { it.key }) { ach ->
            val unlocked = ach.key in uiState.unlockedAchievementKeys
            WarmElevatedCard(
                containerColor = if (unlocked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(pickText(uiState.lang, ach.titleEn, ach.titleFr, ach.titleDarija), style = MaterialTheme.typography.titleSmall)
                    PillBadge(text = if (unlocked) "Unlocked" else "Locked")
                }
                Text(pickText(uiState.lang, ach.descriptionEn, ach.descriptionFr, ach.descriptionDarija), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun WellnessEmergencySupportTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    val viewer = uiState.viewer
    val partner = uiState.partner
    val partnerConsent = uiState.raw.consents[partner] ?: ConsentSettings()
    val partnerCard = if (partnerConsent.emergencyCardVisible) uiState.raw.emergencyCards[partner] else null
    val myCard = uiState.raw.emergencyCards[viewer] ?: EmergencyCardData(viewer)

    var blood by remember(viewer) { mutableStateOf(myCard.bloodType) }
    var allergies by remember(viewer) { mutableStateOf(myCard.allergies) }
    var contact by remember(viewer) { mutableStateOf(myCard.emergencyContact) }
    var water by remember { mutableStateOf("6") }
    var sleep by remember { mutableStateOf("7.5") }
    var walk by remember { mutableStateOf("20") }
    var reflTitle by remember { mutableStateOf("") }
    var reflBody by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            WarmElevatedCard {
                SectionHeader("Daily Wellness & Habits")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(water, { water = it }, label = { Text("Water") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(sleep, { sleep = it }, label = { Text("Sleep h") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(walk, { walk = it }, label = { Text("Walk m") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = { viewModel.repo.logHabit(viewer, water.toIntOrNull() ?: 6, sleep.toDoubleOrNull() ?: 7.5, walk.toIntOrNull() ?: 20, "") },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Log Today's Wellness") }
            }
        }
        item {
            WarmElevatedCard {
                SectionHeader("Consent-Gated Emergency Card")
                OutlinedTextField(blood, { blood = it }, label = { Text("Blood Type") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(allergies, { allergies = it }, label = { Text("Allergies / Meds") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(contact, { contact = it }, label = { Text("Emergency Contact") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = { viewModel.repo.saveEmergencyCard(viewer, myCard.copy(bloodType = blood, allergies = allergies, emergencyContact = contact)); viewModel.showBanner("Emergency card saved.") },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save My Emergency Card") }
                if (partnerCard != null) {
                    Spacer(Modifier.height(8.dp))
                    Text("${partner.displayName}'s Shared Card: Blood ${partnerCard.bloodType} • Allergies ${partnerCard.allergies} • ICE ${partnerCard.emergencyContact}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            WarmElevatedCard {
                SectionHeader("Support & Weekly Reflections")
                OutlinedTextField(reflTitle, { reflTitle = it }, label = { Text("Reflection / Boundary Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(reflBody, { reflBody = it }, label = { Text("Gentle thoughts") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = { viewModel.repo.addSupportReflection(viewer, "weekly_reflection", reflTitle, reflBody); reflTitle = ""; reflBody = "" },
                    enabled = reflTitle.isNotBlank() && reflBody.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Reflection") }
                uiState.raw.supportReflections.take(5).forEach { r ->
                    Text("🕊️ ${r.title} (${r.authorUsername.displayName}): ${r.body}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        item {
            var agTitle by remember { mutableStateOf("") }
            var agBody by remember { mutableStateOf("") }
            WarmElevatedCard {
                SectionHeader("Relationship Agreements & Promises", "Living vows & agreements with version history")
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(agTitle, { agTitle = it }, label = { Text("Agreement Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(agBody, { agBody = it }, label = { Text("Our Promise") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = { viewModel.repo.addAgreement(viewer, agTitle, agBody); agTitle = ""; agBody = "" },
                    enabled = agTitle.isNotBlank() && agBody.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Digital Promise") }
                uiState.raw.agreements.forEach { ag ->
                    Spacer(Modifier.height(8.dp))
                    Text("📜 ${ag.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(ag.promiseText, style = MaterialTheme.typography.bodySmall)
                    Text("Updated by ${ag.updatedBy.displayName} • ${ag.versionHistory.size} previous revision(s)", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun AuditAndBackupTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val currentUser = remember { Firebase.auth.currentUser }
    var joinWsId by remember { mutableStateOf("") }
    var joinCode by remember { mutableStateOf("") }
    var confirmWipe by remember { mutableStateOf(false) }

    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!content.isNullOrBlank() && viewModel.repo.importPortableBackupJson(content)) {
                viewModel.showBanner("Portable JSON backup restored successfully.")
            } else {
                viewModel.showBanner("Invalid backup file.")
            }
        }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            WarmElevatedCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)) {
                SectionHeader("Cloud Sync & QR Partner Pairing", "Live Firestore sync backed by your Google account")
                Spacer(Modifier.height(6.dp))
                Text("Signed in as: ${currentUser?.email ?: currentUser?.displayName ?: "Authenticated Partner"}", style = MaterialTheme.typography.bodySmall)
                Text(
                    text = "Wake Streaks — Idriss ${uiState.raw.wakeStreaks.idrissStreak}d · Imane ${uiState.raw.wakeStreaks.imaneStreak}d · Mutual ${uiState.raw.wakeStreaks.mutualStreak}d",
                    style = MaterialTheme.typography.labelMedium
                )
                Spacer(Modifier.height(6.dp))
                when (val cs = uiState.cloudSyncStatus) {
                    CloudSyncStatus.Loading -> Text("Syncing workspace status...", style = MaterialTheme.typography.bodySmall)
                    is CloudSyncStatus.Error -> Text("Cloud notice: ${cs.message}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    is CloudSyncStatus.Synced -> {
                        val ws = cs.workspace
                        if (ws != null) {
                            Text("Workspace ID: ${ws.id}", style = MaterialTheme.typography.labelMedium)
                            Text("Invite Code: ${ws.inviteCode} · Members: ${ws.memberUids.size}/2 · Rev ${ws.syncRevision}", style = MaterialTheme.typography.labelSmall)
                            val qrBmp = remember(ws.id, ws.inviteCode) {
                                QrAndExportHelper.generateQrBitmap("i2universe://pair?ws=${ws.id}&code=${ws.inviteCode}", 360)
                            }
                            if (qrBmp != null) {
                                Spacer(Modifier.height(8.dp))
                                Image(
                                    bitmap = qrBmp.asImageBitmap(),
                                    contentDescription = "Partner Pairing QR Code",
                                    modifier = Modifier
                                        .size(140.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White)
                                        .padding(6.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { viewModel.syncCurrentWorkspaceNow(quiet = false) },
                        modifier = Modifier.weight(1f).testTag("sync_now_btn")
                    ) { Text("Sync Snapshot Now") }
                    OutlinedButton(
                        onClick = { signOutFromUniverse(credentialManager, scope) },
                        modifier = Modifier.weight(1f).testTag("sign_out_btn")
                    ) { Text("Sign Out") }
                }
                Spacer(Modifier.height(10.dp))
                Text("Pair with Partner's Workspace", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(joinWsId, { joinWsId = it }, label = { Text("Workspace ID") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(joinCode, { joinCode = it }, label = { Text("Invite Code") }, singleLine = true, modifier = Modifier.width(120.dp))
                }
                Spacer(Modifier.height(6.dp))
                FilledTonalButton(
                    onClick = {
                        viewModel.joinPartnerWorkspace(joinWsId, joinCode)
                        joinWsId = ""; joinCode = ""
                    },
                    enabled = joinWsId.isNotBlank() && joinCode.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Join Partner Workspace") }
            }
        }
        item {
            WarmElevatedCard {
                SectionHeader("Portable Backup, PDF Export & Data Control", "Archive JSON, generate PDF keepsakes, restore, or erase private data")
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            val jsonText = viewModel.repo.exportPortableBackupJson()
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/json"
                                putExtra(Intent.EXTRA_SUBJECT, "I2 Universe Backup")
                                putExtra(Intent.EXTRA_TEXT, jsonText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Export I² Universe Backup"))
                        },
                        modifier = Modifier.weight(1f).testTag("export_backup_btn")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("JSON")
                    }
                    FilledTonalButton(
                        onClick = {
                            if (!QrAndExportHelper.exportCoupleSummaryPdf(context, uiState.raw, uiState.viewer)) {
                                viewModel.showBanner("Could not create PDF summary.")
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("export_pdf_btn")
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF")
                    }
                    OutlinedButton(
                        onClick = { restoreLauncher.launch(arrayOf("application/json", "text/*")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Restore")
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = { confirmWipe = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Erase ${uiState.viewer.displayName}'s Private Records", color = MaterialTheme.colorScheme.error)
                }
            }
        }
        if (uiState.raw.notificationLogs.isNotEmpty()) {
            item { SectionHeader("Notification History (${uiState.raw.notificationLogs.size})") }
            items(uiState.raw.notificationLogs.take(15), key = { it.id }) { n ->
                WarmElevatedCard {
                    Text("🔔 ${n.title}", style = MaterialTheme.typography.titleSmall)
                    Text(n.body, style = MaterialTheme.typography.bodySmall)
                    Text(n.createdAt.take(19).replace('T', ' '), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        item { SectionHeader("Sensitive Access & Consent Audit Log") }
        items(uiState.raw.accessLogs, key = { it.id }) { log ->
            WarmElevatedCard {
                Text("${log.actorUsername.displayName} • ${log.action}", style = MaterialTheme.typography.titleSmall)
                Text(log.detail, style = MaterialTheme.typography.bodySmall)
                Text(log.createdAt.take(19).replace('T', ' '), style = MaterialTheme.typography.labelSmall)
            }
        }
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text("Erase Private Records?") },
            text = { Text("This deletes ${uiState.viewer.displayName}'s private journals, private vault items, and private emergency card on this device.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.repo.wipePersonalPrivateData(uiState.viewer)
                        confirmWipe = false
                        viewModel.showBanner("Private records erased.")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Erase") }
            },
            dismissButton = { TextButton(onClick = { confirmWipe = false }) { Text("Cancel") } }
        )
    }
}
