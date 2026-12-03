package com.aistudio.i2universe.ui.screens

import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.unit.sp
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

    Column(modifier = Modifier.fillMaxSize()) {
        SubTabStrip(
            tabs = listOf(
                "cycle" to "Cycle",
                "consent" to "Sharing",
                "profile" to "Appearance",
                "wellness" to "Habits & Support",
                "audit" to "Privacy & Data"
            ),
            selectedKey = subTab,
            onSelect = { subTab = it },
            modifier = Modifier.padding(vertical = 8.dp)
        )

        when (subTab) {
            "cycle" -> CycleTab(uiState, viewModel)
            "consent" -> ConsentMatrixTab(uiState, viewModel)
            "profile" -> ThemesStatsTab(uiState, viewModel)
            "wellness" -> WellnessEmergencySupportTab(uiState, viewModel)
            "audit" -> AuditAndBackupTab(uiState, viewModel)
        }
    }
}

@Composable
private fun ConsentMatrixTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    val viewer = uiState.viewer
    val consent = uiState.raw.consents[viewer] ?: ConsentSettings()
    val partnerName = viewer.partner().displayName
    // Each switch: label, what it does, current value, how to change it.
    data class Toggle(val label: String, val detail: String, val on: Boolean, val update: (Boolean) -> ConsentSettings)

    val general = listOf(
        Toggle("Distance", "$partnerName sees how far apart you are", consent.gpsDistance) { consent.copy(gpsDistance = it) },
        Toggle("Location on map", "$partnerName sees your pin on the map", consent.gpsMap) { consent.copy(gpsMap = it) },
        Toggle("Mood", "Your mood and status note", consent.moodVisibility) { consent.copy(moodVisibility = it) },
        Toggle("Availability", "Free, busy, sleeping…", consent.availabilityVisibility) { consent.copy(availabilityVisibility = it) },
        Toggle("Read receipts", "Show when you've read messages", consent.readReceipts) { consent.copy(readReceipts = it) },
        Toggle("Emergency card", "Your emergency info", consent.emergencyCardVisible) { consent.copy(emergencyCardVisible = it) }
    )
    val cycle = if (viewer == PartnerUsername.IMANE) listOf(
        Toggle("Cycle phase", "A general phase, never late status", consent.cyclePhase) { consent.copy(cyclePhase = it) },
        Toggle("Next period estimate", "The estimated date and window", consent.cycleNextPeriod) { consent.copy(cycleNextPeriod = it) },
        Toggle("Comfort & energy", "Your daily check-in levels", consent.cycleWellness) { consent.copy(cycleWellness = it) },
        Toggle("Symptoms", "Symptoms you log today", consent.cycleSymptoms) { consent.copy(cycleSymptoms = it) },
        Toggle("Support requests", "What you'd like help with", consent.cycleSupport) { consent.copy(cycleSupport = it) }
    ) else emptyList()

    @Composable
    fun Section(title: String, footer: String, toggles: List<Toggle>) {
        Text(title.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, bottom = 8.dp))
        GroupedCard {
            toggles.forEachIndexed { i, t ->
                if (i > 0) RowDivider()
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(t.label, style = MaterialTheme.typography.bodyLarge)
                        Text(t.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = t.on,
                        onCheckedChange = { v -> viewModel.repo.updateConsent(viewer, t.update(v), "${t.label} -> $v") },
                        modifier = Modifier.testTag("consent_switch_${t.label.lowercase().replace(' ', '_')}")
                    )
                }
            }
        }
        Text(footer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp))
    }

    // iOS Settings layout: uppercase section headers, grouped rows, explanatory footers.
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item { Section("Shared with $partnerName", "Everything is off until you turn it on. Changes apply right away and are logged.", general) }
        if (cycle.isNotEmpty()) {
            item { Section("Cycle", "Late status and your private notes are never shared.", cycle) }
        }
    }
}

@Composable
private fun ThemesStatsTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    val viewer = uiState.viewer
    val ws = uiState.raw.workspace
    val context = LocalContext.current
    val bioSupported = remember(context) { canUseBiometrics(context) }
    var newAppPin by remember { mutableStateOf("") }
    var notifGranted by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }
    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        notifGranted = ok
        if (ok) viewModel.showBanner("Notifications turned on.")
    }

    @Composable
    fun Header(t: String) = Text(t.uppercase(), style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 16.dp, bottom = 8.dp))

    @Composable
    fun Footer(t: String) = Text(t, style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp))

    @Composable
    fun SwitchRow(label: String, checked: Boolean, tag: String? = null, onChange: (Boolean) -> Unit) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Switch(checked = checked, onCheckedChange = onChange, modifier = if (tag != null) Modifier.testTag(tag) else Modifier)
        }
    }

    @Composable
    fun CheckRow(label: String, detail: String? = null, selected: Boolean, onClick: () -> Unit) {
        Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.bodyLarge)
                if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (selected) Icon(Icons.Filled.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
        }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        // ---------- Appearance ----------
        item {
            Header("Appearance")
            GroupedCard {
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    ThemePreset.entries.forEach { preset ->
                        val active = uiState.themePreset == preset
                        Box(
                            Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button) { viewModel.repo.setThemePreset(viewer, preset) }
                                .padding(8.dp).clip(CircleShape).background(Color(themeAccent(preset)))
                                .border(if (active) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (active) Icon(Icons.Filled.Check, contentDescription = "${preset.label} selected", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                RowDivider()
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row {
                        Text("Text size", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text("${(ws.fontScale * 100).toInt()}%", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Slider(value = ws.fontScale, onValueChange = { viewModel.repo.updateAccessibilityPrefs(fontScale = it) }, valueRange = 0.85f..1.35f)
                }
                RowDivider()
                SwitchRow("Reduce motion", ws.reducedMotion) { viewModel.repo.setReducedMotion(it) }
            }
            Footer("${uiState.themePreset.label}. Each of you has your own theme.")
        }
        item {
            Header("Headline font")
            GroupedCard {
                FontPreset.entries.filter { it != FontPreset.CAIRO_ARABIC }.forEachIndexed { i, fp ->
                    if (i > 0) RowDivider()
                    CheckRow(fp.label, selected = uiState.fontPreset == fp) { viewModel.repo.setFontPreset(viewer, fp) }
                }
            }
        }

        // ---------- Home ----------
        item {
            val moduleLabels = mapOf(
                "clocks" to "Clocks", "quick_bar" to "Shortcuts", "wake_studio" to "Wake-ups", "mood_affection" to "Mood",
                "live_widget" to "Widget", "journey" to "Journey", "distance_checkin" to "Distance"
            )
            Header("Home screen")
            GroupedCard {
                ws.dashboardOrder.forEachIndexed { idx, modId ->
                    if (idx > 0) RowDivider()
                    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 2.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(moduleLabels[modId] ?: modId, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.repo.moveDashboardModule(modId, -1) }, enabled = idx > 0) {
                            Icon(Icons.Filled.ArrowUpward, contentDescription = "Move ${moduleLabels[modId]} up", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { viewModel.repo.moveDashboardModule(modId, 1) }, enabled = idx < ws.dashboardOrder.lastIndex) {
                            Icon(Icons.Filled.ArrowDownward, contentDescription = "Move ${moduleLabels[modId]} down", modifier = Modifier.size(18.dp))
                        }
                        Switch(checked = modId !in ws.hiddenDashboardModules, onCheckedChange = { viewModel.repo.toggleDashboardModule(modId) })
                    }
                }
            }
            Footer("Turn sections on or off and set their order on Home.")
        }
        item {
            Header("Experience")
            GroupedCard {
                ExperienceMode.entries.forEachIndexed { i, mode ->
                    if (i > 0) RowDivider()
                    CheckRow(mode.label, mode.description, uiState.experienceMode == mode) { viewModel.repo.setExperienceMode(viewer, mode) }
                }
            }
        }

        // ---------- Sounds & security ----------
        item {
            Header("Sounds & haptics")
            GroupedCard {
                SwitchRow("Sound effects", ws.soundEffectsEnabled) { viewModel.repo.updateAccessibilityPrefs(soundEffects = it) }
                RowDivider()
                SwitchRow("Haptics", ws.hapticsEnabled) { viewModel.repo.updateAccessibilityPrefs(haptics = it) }
            }
        }
        item {
            Header("Privacy & security")
            GroupedCard {
                if (bioSupported) {
                    SwitchRow("Require fingerprint or device unlock", ws.biometricLockEnabled) { viewModel.repo.updateAccessibilityPrefs(biometricLock = it) }
                    RowDivider()
                }
                SwitchRow("Block screenshots & app preview", ws.screenCaptureRestricted, "flag_secure_switch") {
                    viewModel.repo.updateAccessibilityPrefs(screenCaptureRestricted = it)
                }
                RowDivider()
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newAppPin,
                        onValueChange = { newAppPin = it.filter { ch -> ch.isDigit() }.take(8) },
                        placeholder = { Text(if (ws.appLockPin.isNullOrBlank()) "App PIN (4–8 digits)" else "Change PIN") },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword),
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { viewModel.repo.updateAccessibilityPrefs(appLockPin = newAppPin); newAppPin = ""; viewModel.showBanner("App PIN set.") },
                        enabled = newAppPin.length >= 4
                    ) { Text("Set") }
                }
                if (!ws.appLockPin.isNullOrBlank()) {
                    RowDivider()
                    Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { viewModel.repo.updateAccessibilityPrefs(clearAppLockPin = true) }.padding(16.dp)) {
                        Text("Turn off app PIN", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted) {
                    RowDivider()
                    Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }.padding(16.dp)) {
                        Text("Allow notifications", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Footer(if (ws.appLockPin.isNullOrBlank()) "Add a PIN to lock the app when it opens." else "The app asks for your PIN when it opens.")
        }

        // ---------- Achievements ----------
        item {
            val all = uiState.extras?.achievements.orEmpty()
            Header("Achievements · ${uiState.unlockedAchievementKeys.size} of ${all.size}")
            GroupedCard {
                all.forEachIndexed { i, ach ->
                    val unlocked = ach.key in uiState.unlockedAchievementKeys
                    if (i > 0) RowDivider()
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (unlocked) "🏆" else "🔒", fontSize = 20.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(ach.titleEn, style = MaterialTheme.typography.bodyLarge,
                                color = if (unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(ach.descriptionEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsHeader(t: String) = Text(t.uppercase(), style = MaterialTheme.typography.labelMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 16.dp, bottom = 8.dp))

@Composable
private fun SettingsFooter(t: String) = Text(t, style = MaterialTheme.typography.bodySmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp))

/** An iOS-style tappable row: accent text for actions, red for destructive ones. */
@Composable
private fun ActionRow(label: String, onClick: () -> Unit, tag: String? = null, destructive: Boolean = false, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, enabled: Boolean = true) {
    val c = when { !enabled -> MaterialTheme.colorScheme.onSurfaceVariant; destructive -> MaterialTheme.colorScheme.error; else -> MaterialTheme.colorScheme.primary }
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) { Icon(icon, contentDescription = null, tint = c, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(12.dp)) }
        Text(label, style = MaterialTheme.typography.bodyLarge, color = c)
    }
}

@Composable
private fun ValueRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun FormBlock(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)

@Composable
private fun WellnessEmergencySupportTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    val viewer = uiState.viewer
    val partner = uiState.partner
    val partnerConsent = uiState.raw.consents[partner] ?: ConsentSettings()
    val partnerCard = if (partnerConsent.emergencyCardVisible) uiState.raw.emergencyCards[partner] else null
    val myCard = uiState.raw.emergencyCards[viewer] ?: EmergencyCardData(viewer)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val num = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)

    var blood by remember(viewer) { mutableStateOf(myCard.bloodType) }
    var allergies by remember(viewer) { mutableStateOf(myCard.allergies) }
    var contact by remember(viewer) { mutableStateOf(myCard.emergencyContact) }
    var water by remember { mutableStateOf("6") }
    var sleep by remember { mutableStateOf("7.5") }
    var walk by remember { mutableStateOf("20") }
    var reflTitle by remember { mutableStateOf("") }
    var reflBody by remember { mutableStateOf("") }
    var agTitle by remember { mutableStateOf("") }
    var agBody by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        item {
            SettingsHeader("Today")
            GroupedCard {
                FormBlock {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(water, { water = it }, label = { Text("Water (glasses)") }, singleLine = true, keyboardOptions = num, modifier = Modifier.weight(1f))
                        OutlinedTextField(sleep, { sleep = it }, label = { Text("Sleep (h)") }, singleLine = true, keyboardOptions = num, modifier = Modifier.weight(1f))
                        OutlinedTextField(walk, { walk = it }, label = { Text("Walk (min)") }, singleLine = true, keyboardOptions = num, modifier = Modifier.weight(1f))
                    }
                }
                RowDivider()
                ActionRow("Log today", { viewModel.repo.logHabit(viewer, water.toIntOrNull() ?: 6, sleep.toDoubleOrNull() ?: 7.5, walk.toIntOrNull() ?: 20, ""); viewModel.showBanner("Logged.") })
            }
        }
        item {
            SettingsHeader("My emergency card")
            GroupedCard {
                FormBlock {
                    OutlinedTextField(blood, { blood = it }, label = { Text("Blood type") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(allergies, { allergies = it }, label = { Text("Allergies & medication") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(contact, { contact = it }, label = { Text("Emergency contact") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                RowDivider()
                ActionRow("Save card", { viewModel.repo.saveEmergencyCard(viewer, myCard.copy(bloodType = blood, allergies = allergies, emergencyContact = contact)); viewModel.showBanner("Emergency card saved.") })
            }
            SettingsFooter("${partner.displayName} sees this only if you allow it under Sharing.")
        }
        if (partnerCard != null) item {
            SettingsHeader("${partner.displayName}'s emergency card")
            GroupedCard {
                ValueRow("Blood type", partnerCard.bloodType.ifBlank { "—" })
                RowDivider(); ValueRow("Allergies", partnerCard.allergies.ifBlank { "—" })
                RowDivider(); ValueRow("Contact", partnerCard.emergencyContact.ifBlank { "—" })
            }
        }
        item {
            SettingsHeader("Weekly reflection")
            GroupedCard {
                uiState.raw.supportReflections.take(5).forEach { r ->
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(r.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                        Text(r.body, style = MaterialTheme.typography.bodyMedium, color = muted, maxLines = 3)
                        Text(r.authorUsername.displayName, style = MaterialTheme.typography.labelSmall, color = muted)
                    }
                    RowDivider()
                }
                FormBlock {
                    OutlinedTextField(reflTitle, { reflTitle = it }, label = { Text("Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(reflBody, { reflBody = it }, label = { Text("Your thoughts") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
                RowDivider()
                ActionRow("Save reflection", { viewModel.repo.addSupportReflection(viewer, "weekly_reflection", reflTitle, reflBody); reflTitle = ""; reflBody = "" },
                    enabled = reflTitle.isNotBlank() && reflBody.isNotBlank())
            }
        }
        item {
            SettingsHeader("Our agreements")
            GroupedCard {
                uiState.raw.agreements.forEach { ag ->
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(ag.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                        Text(ag.promiseText, style = MaterialTheme.typography.bodyMedium, color = muted)
                        Text("Updated by ${ag.updatedBy.displayName} · ${ag.versionHistory.size} earlier version${if (ag.versionHistory.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelSmall, color = muted)
                    }
                    RowDivider()
                }
                FormBlock {
                    OutlinedTextField(agTitle, { agTitle = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(agBody, { agBody = it }, label = { Text("Our promise") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
                RowDivider()
                ActionRow("Add agreement", { viewModel.repo.addAgreement(viewer, agTitle, agBody); agTitle = ""; agBody = "" },
                    enabled = agTitle.isNotBlank() && agBody.isNotBlank())
            }
            SettingsFooter("Editing an agreement keeps the earlier versions.")
        }
    }
}

@Composable
private fun AuditAndBackupTab(uiState: UniverseUiState, viewModel: UniverseViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val currentUser = remember { Firebase.auth.currentUser }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    var joinWsId by remember { mutableStateOf("") }
    var joinCode by remember { mutableStateOf("") }
    var confirmWipe by remember { mutableStateOf(false) }
    var confirmRestore by remember { mutableStateOf(false) }
    var confirmSignOut by remember { mutableStateOf(false) }
    var showLog by remember { mutableStateOf(false) }

    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val content = runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
            viewModel.showBanner(if (!content.isNullOrBlank() && viewModel.repo.importPortableBackupJson(content)) "Backup restored." else "That file isn't a valid backup.")
        }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        // ---------- Account ----------
        item {
            SettingsHeader("Account")
            GroupedCard {
                ValueRow("Signed in as", currentUser?.email?.substringBefore('@') ?: currentUser?.displayName ?: uiState.viewer.displayName)
                RowDivider()
                val status = when (val cs = uiState.cloudSyncStatus) {
                    CloudSyncStatus.Loading -> "Syncing…"
                    is CloudSyncStatus.Error -> "Problem"
                    is CloudSyncStatus.Synced -> if (cs.workspace != null) "Up to date" else "Not paired"
                }
                ValueRow("Sync", status)
                (uiState.cloudSyncStatus as? CloudSyncStatus.Error)?.let {
                    Text(it.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
                }
                RowDivider()
                ActionRow("Sync now", { viewModel.syncCurrentWorkspaceNow(quiet = false) }, tag = "sync_now_btn")
                RowDivider()
                ActionRow("Restore from cloud", { confirmRestore = true }, tag = "restore_cloud_btn")
            }
            SettingsFooter("Restore replaces what's on this phone with the last copy saved to your shared space.")
        }
        // ---------- Pairing ----------
        item {
            SettingsHeader("Pairing")
            GroupedCard {
                val ws = (uiState.cloudSyncStatus as? CloudSyncStatus.Synced)?.workspace
                if (ws != null) {
                    ValueRow("Members", "${ws.memberUids.size} of 2")
                    RowDivider(); ValueRow("Invite code", ws.inviteCode)
                    RowDivider()
                    val qrBmp = remember(ws.id, ws.inviteCode) { QrAndExportHelper.generateQrBitmap("i2universe://pair?ws=${ws.id}&code=${ws.inviteCode}", 360) }
                    if (qrBmp != null) {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            Image(bitmap = qrBmp.asImageBitmap(), contentDescription = "Pairing QR code",
                                modifier = Modifier.size(160.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).padding(8.dp))
                        }
                        RowDivider()
                    }
                }
                FormBlock {
                    OutlinedTextField(joinWsId, { joinWsId = it }, label = { Text("Partner's workspace ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(joinCode, { joinCode = it }, label = { Text("Invite code") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                RowDivider()
                ActionRow("Join partner's space", { viewModel.joinPartnerWorkspace(joinWsId, joinCode); joinWsId = ""; joinCode = "" },
                    enabled = joinWsId.isNotBlank() && joinCode.isNotBlank())
            }
            SettingsFooter("Scan the QR code on your partner's phone, or type their workspace ID and code.")
        }
        // ---------- Backup ----------
        item {
            SettingsHeader("Backup & export")
            GroupedCard {
                ActionRow("Export backup (JSON)", {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_SUBJECT, "I² Universe backup")
                        putExtra(Intent.EXTRA_TEXT, viewModel.repo.exportPortableBackupJson())
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Export backup"))
                }, tag = "export_backup_btn", icon = Icons.Filled.Download)
                RowDivider()
                ActionRow("Export summary (PDF)", {
                    if (!QrAndExportHelper.exportCoupleSummaryPdf(context, uiState.raw, uiState.viewer)) viewModel.showBanner("Couldn't create the PDF.")
                }, tag = "export_pdf_btn", icon = Icons.Filled.PictureAsPdf)
                RowDivider()
                ActionRow("Restore from a file", { restoreLauncher.launch(arrayOf("application/json", "text/*")) }, icon = Icons.Filled.UploadFile)
            }
        }
        // ---------- Activity ----------
        item {
            SettingsHeader("Activity")
            GroupedCard {
                Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { showLog = !showLog }.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Access log", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Text("${uiState.raw.accessLogs.size + uiState.raw.notificationLogs.size}", style = MaterialTheme.typography.bodyLarge, color = muted)
                    Icon(if (showLog) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = if (showLog) "Hide" else "Show", tint = muted)
                }
                if (showLog) {
                    (uiState.raw.notificationLogs.take(15).map { Triple(it.title, it.body, it.createdAt) } +
                        uiState.raw.accessLogs.take(30).map { Triple("${it.actorUsername.displayName} · ${it.action}", it.detail, it.createdAt) })
                        .sortedByDescending { it.third }.forEach { (t, d, at) ->
                            RowDivider()
                            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                                Text(t, style = MaterialTheme.typography.bodyMedium)
                                if (d.isNotBlank()) Text(d, style = MaterialTheme.typography.bodySmall, color = muted, maxLines = 2)
                                Text(at.take(16).replace('T', ' '), style = MaterialTheme.typography.labelSmall, color = muted)
                            }
                        }
                }
            }
        }
        // ---------- Destructive, last ----------
        item {
            GroupedCard {
                ActionRow("Sign out", { confirmSignOut = true }, tag = "sign_out_btn", destructive = true)
                RowDivider()
                ActionRow("Erase my private records", { confirmWipe = true }, destructive = true, icon = Icons.Filled.DeleteForever)
            }
            SettingsFooter("Erasing removes your private journals, vault items and emergency card from this phone.")
        }
    }

    if (confirmRestore) AlertDialog(
        onDismissRequest = { confirmRestore = false },
        title = { Text("Restore from cloud?") },
        text = { Text("This replaces everything on this phone with the last copy saved to your shared space. Use it after reinstalling or if data went missing.") },
        confirmButton = { TextButton(onClick = { confirmRestore = false; viewModel.restoreFromCloud() }) { Text("Restore") } },
        dismissButton = { TextButton(onClick = { confirmRestore = false }) { Text("Cancel") } }
    )
    if (confirmSignOut) AlertDialog(
        onDismissRequest = { confirmSignOut = false },
        title = { Text("Sign out?") },
        text = { Text("Your data stays in your shared space. Sign in again to get it back.") },
        confirmButton = { TextButton(onClick = { confirmSignOut = false; signOutFromUniverse(credentialManager, scope) }) { Text("Sign out", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { confirmSignOut = false }) { Text("Cancel") } }
    )
    if (confirmWipe) AlertDialog(
        onDismissRequest = { confirmWipe = false },
        title = { Text("Erase private records?") },
        text = { Text("This deletes ${uiState.viewer.displayName}'s private journals, private vault items and private emergency card on this phone.") },
        confirmButton = {
            TextButton(onClick = { viewModel.repo.wipePersonalPrivateData(uiState.viewer); confirmWipe = false; viewModel.showBanner("Private records erased.") }) {
                Text("Erase", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = { confirmWipe = false }) { Text("Cancel") } }
    )
}

/** The swatch shows each theme's accent: the preset backgrounds are near-white and vanish on a white card. */
private fun themeAccent(p: ThemePreset): Long = when (p) {
    ThemePreset.ROMANTIC_CREAM -> 0xFF7A1C3D
    ThemePreset.BURGUNDY -> 0xFF6B1433
    ThemePreset.MIDNIGHT -> 0xFFE06C93
    ThemePreset.SOFT_LAVENDER -> 0xFF6B3E8C
    ThemePreset.OCEAN_BLUE -> 0xFF1B5B7E
    ThemePreset.FOREST_GREEN -> 0xFF1E563F
    ThemePreset.RAMADAN -> 0xFF8A4B18
}
