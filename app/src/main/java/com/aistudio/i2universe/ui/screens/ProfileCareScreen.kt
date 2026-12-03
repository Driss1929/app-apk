package com.aistudio.i2universe.ui.screens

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
                SectionHeader("Habits")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(water, { water = it }, label = { Text("Water") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(sleep, { sleep = it }, label = { Text("Sleep h") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(walk, { walk = it }, label = { Text("Walk m") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.repo.logHabit(viewer, water.toIntOrNull() ?: 6, sleep.toDoubleOrNull() ?: 7.5, walk.toIntOrNull() ?: 20, "") },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Log Today's Wellness") }
            }
        }
        item {
            WarmElevatedCard {
                SectionHeader("Emergency Card")
                OutlinedTextField(blood, { blood = it }, label = { Text("Blood Type") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(allergies, { allergies = it }, label = { Text("Allergies / Meds") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(contact, { contact = it }, label = { Text("Emergency Contact") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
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
                SectionHeader("Weekly Reflection")
                OutlinedTextField(reflTitle, { reflTitle = it }, label = { Text("Reflection / Boundary Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(reflBody, { reflBody = it }, label = { Text("Gentle thoughts") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.repo.addSupportReflection(viewer, "weekly_reflection", reflTitle, reflBody); reflTitle = ""; reflBody = "" },
                    enabled = reflTitle.isNotBlank() && reflBody.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Reflection") }
                uiState.raw.supportReflections.take(5).forEach { r ->
                    Text("${r.title} (${r.authorUsername.displayName}): ${r.body}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        item {
            var agTitle by remember { mutableStateOf("") }
            var agBody by remember { mutableStateOf("") }
            WarmElevatedCard {
                SectionHeader("Agreements", "Living vows & agreements with version history")
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(agTitle, { agTitle = it }, label = { Text("Agreement Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(agBody, { agBody = it }, label = { Text("Our Promise") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.repo.addAgreement(viewer, agTitle, agBody); agTitle = ""; agBody = "" },
                    enabled = agTitle.isNotBlank() && agBody.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Digital Promise") }
                uiState.raw.agreements.forEach { ag ->
                    Spacer(Modifier.height(8.dp))
                    Text(ag.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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
                SectionHeader("Sync & Pairing", "Live Firestore sync backed by your Google account")
                Spacer(Modifier.height(8.dp))
                Text("Signed in as: ${currentUser?.email ?: currentUser?.displayName ?: "Authenticated Partner"}", style = MaterialTheme.typography.bodySmall)
                Text(
                    text = "Wake streaks: Idriss ${uiState.raw.wakeStreaks.idrissStreak}d · Imane ${uiState.raw.wakeStreaks.imaneStreak}d · Mutual ${uiState.raw.wakeStreaks.mutualStreak}d",
                    style = MaterialTheme.typography.labelMedium
                )
                Spacer(Modifier.height(8.dp))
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
                                        .padding(8.dp)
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
                Spacer(Modifier.height(8.dp))
                var confirmRestore by remember { mutableStateOf(false) }
                OutlinedButton(
                    onClick = { confirmRestore = true },
                    modifier = Modifier.fillMaxWidth().testTag("restore_cloud_btn")
                ) { Text("Restore from cloud") }
                if (confirmRestore) {
                    AlertDialog(
                        onDismissRequest = { confirmRestore = false },
                        title = { Text("Restore from cloud?") },
                        text = { Text("This replaces everything on this phone with the last copy saved to your shared space. Use it after reinstalling or if data went missing.") },
                        confirmButton = {
                            TextButton(onClick = { confirmRestore = false; viewModel.restoreFromCloud() }) { Text("Restore") }
                        },
                        dismissButton = { TextButton(onClick = { confirmRestore = false }) { Text("Cancel") } }
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text("Pair with Partner's Workspace", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(joinWsId, { joinWsId = it }, label = { Text("Workspace ID") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(joinCode, { joinCode = it }, label = { Text("Invite Code") }, singleLine = true, modifier = Modifier.width(120.dp))
                }
                Spacer(Modifier.height(8.dp))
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
                SectionHeader("Backup & Export", "Archive JSON, generate PDF keepsakes, restore, or erase private data")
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
                    Spacer(Modifier.width(8.dp))
                    Text("Erase ${uiState.viewer.displayName}'s Private Records", color = MaterialTheme.colorScheme.error)
                }
            }
        }
        if (uiState.raw.notificationLogs.isNotEmpty()) {
            item { SectionHeader("Notification History (${uiState.raw.notificationLogs.size})") }
            items(uiState.raw.notificationLogs.take(15), key = { it.id }) { n ->
                WarmElevatedCard {
                    Text(n.title, style = MaterialTheme.typography.titleSmall)
                    Text(n.body, style = MaterialTheme.typography.bodySmall)
                    Text(n.createdAt.take(19).replace('T', ' '), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        item { SectionHeader("Access Log") }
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
