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
            modifier = Modifier.padding(start = 16.dp, bottom = 6.dp))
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
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp))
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
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            WarmElevatedCard {
                SectionHeader("Theme", "Personalized per account (${viewer.displayName})")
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
                "clocks" to "Clocks",
                "quick_bar" to "Shortcuts",
                "wake_studio" to "Wake-ups",
                "mood_affection" to "Mood",
                "live_widget" to "Widget",
                "journey" to "Journey",
                "distance_checkin" to "Distance"
            )
            WarmElevatedCard {
                SectionHeader("Home Layout", "Show, hide, or reorder home sections")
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
                SectionHeader("Accessibility & Security", "Typography scale, FLAG_SECURE, haptics & PIN/Biometrics")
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
                SectionHeader("Habits")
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
                SectionHeader("Emergency Card")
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
                SectionHeader("Weekly Reflection")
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
                SectionHeader("Agreements", "Living vows & agreements with version history")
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
                SectionHeader("Sync & Pairing", "Live Firestore sync backed by your Google account")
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
