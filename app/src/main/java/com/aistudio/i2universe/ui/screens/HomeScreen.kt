package com.aistudio.i2universe.ui.screens

import kotlinx.coroutines.launch
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.aistudio.i2universe.R
import com.aistudio.i2universe.domain.*
import com.aistudio.i2universe.ui.components.*
import com.aistudio.i2universe.ui.viewmodel.UniverseUiState
import com.aistudio.i2universe.ui.viewmodel.UniverseViewModel
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun HomeScreen(
    uiState: UniverseUiState,
    viewModel: UniverseViewModel,
    onOpenChapter: (Int) -> Unit,
    onOpenPlay: () -> Unit,
    onOpenSearch: () -> Unit = {},
    onOpenAi: () -> Unit = {},
    onOpenCalmStudio: () -> Unit = {}
) {
    val context = LocalContext.current
    val repo = viewModel.repo
    val raw = uiState.raw
    val viewer = uiState.viewer
    val partner = uiState.partner
    val ws = raw.workspace

    var showWidgetEditor by remember { mutableStateOf(false) }
    var showDatesDialog by remember { mutableStateOf(false) }
    var showCountdownDialog by remember { mutableStateOf(false) }
    var moodNote by remember { mutableStateOf(raw.presence[viewer]?.note.orEmpty()) }
    var checkInNote by remember { mutableStateOf("") }

    val photoScope = androidx.compose.runtime.rememberCoroutineScope()
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoScope.launch {
            val copy = MediaImport.importImage(context, uri)
            if (copy == null) {
                viewModel.showBanner("That photo couldn't be added.")
                return@launch
            }
            repo.updateWorkspaceDates(
                nickname = ws.coupleNickname,
                relationshipStart = ws.relationshipStartDate,
                firstMeeting = ws.firstMeetingDate,
                nextMeeting = ws.nextMeetingDate,
                anniversary = ws.anniversaryDate,
                couplePhotoUri = copy
            )
            viewModel.sharePhotos(context, listOf(copy))
            viewModel.showBanner("Cover photo updated.")
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.captureRealGpsLocation(context, viewer)
        } else {
            viewModel.showBanner("Location permission denied. Your privacy remains untouched.")
        }
    }

    val dualDate = remember(uiState.lang) { formatDualCalendarDate(lang = uiState.lang) }
    val idrissTime = remember(ws.perUserTimezone, uiState.lang) {
        formatTimeInZone(ws.perUserTimezone[PartnerUsername.IDRISS] ?: "Africa/Casablanca", uiState.lang)
    }
    val imaneTime = remember(ws.perUserTimezone, uiState.lang) {
        formatTimeInZone(ws.perUserTimezone[PartnerUsername.IMANE] ?: "Africa/Casablanca", uiState.lang)
    }

    val skyData = remember { SunCalc.computeCitySky(33.5731, -7.5898, 1) }

    val canonicalModuleOrder = remember {
        listOf(
            "clocks",
            "quick_bar",
            "wake_studio",
            "mood_affection",
            "live_widget",
            "journey",
            "distance_checkin"
        )
    }
    val orderedVisibleModules = remember(ws.dashboardOrder, ws.hiddenDashboardModules, uiState.experienceMode) {
        val normalized = (ws.dashboardOrder + canonicalModuleOrder).distinct()
        normalized.filter { moduleId ->
            moduleId !in ws.hiddenDashboardModules &&
                (moduleId != "live_widget" || uiState.experienceMode != ExperienceMode.SIMPLE)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. HERO SANCTUARY CARD (Pinned)
        item(key = "hero_sanctuary") {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(225.dp)
                ) {
                    if (!ws.couplePhotoUri.isNullOrBlank()) {
                        SyncedImage(
                            uri = ws.couplePhotoUri,
                            contentDescription = "Couple cover photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            fetch = { viewModel.ensurePhoto(context, it) }
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.hero_couple_sanctuary),
                            contentDescription = "Idriss and Imane couple sanctuary banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.18f),
                                        Color(0xFF280B16).copy(alpha = 0.84f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PillBadge(
                                text = uiState.connectionMode.label,
                                color = Color.White.copy(alpha = 0.22f),
                                textColor = Color.White
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                IconButton(
                                    onClick = {
                                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "Pick couple cover photo", tint = Color.White)
                                }
                                IconButton(
                                    onClick = { showDatesDialog = true },
                                    modifier = Modifier.size(48.dp).testTag("edit_dates_btn")
                                ) {
                                    Icon(Icons.Filled.EditCalendar, contentDescription = "Edit relationship dates", tint = Color.White)
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = ws.coupleNickname,
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White
                            )
                            val daysText = ws.relationshipStartDate?.let { startStr ->
                                runCatching {
                                    val days = ChronoUnit.DAYS.between(LocalDate.parse(startStr), LocalDate.now())
                                    "$days days together • Since $startStr"
                                }.getOrNull()
                            } ?: "Tap calendar icon to set your authentic relationship start date"
                            Text(
                                text = daysText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            Text(
                                text = "${dualDate.gregorian}  •  ${dualDate.hijri}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFFE5EE)
                            )
                        }
                    }
                }
            }
        }

        // 2..N CUSTOMIZABLE DASHBOARD MODULES
        items(orderedVisibleModules, key = { it }) { moduleId ->
            when (moduleId) {
                "clocks" -> {
                    WarmElevatedCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Idriss", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(idrissTime, style = MaterialTheme.typography.headlineMedium)
                            }
                            FilledTonalButton(
                                onClick = {
                                    val next = if (uiState.connectionMode == ConnectionMode.TOGETHER) {
                                        ConnectionMode.LONG_DISTANCE
                                    } else ConnectionMode.TOGETHER
                                    repo.setConnectionMode(viewer, next)
                                },
                                modifier = Modifier.testTag("toggle_connection_mode_btn")
                            ) {
                                Icon(
                                    if (uiState.connectionMode == ConnectionMode.TOGETHER) Icons.Filled.Favorite else Icons.Filled.FlightTakeoff,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (uiState.connectionMode == ConnectionMode.TOGETHER) "Together" else "Long Distance")
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Imane", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(imaneTime, style = MaterialTheme.typography.headlineMedium)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${skyData.moonEmoji} ${skyData.moonPhaseName} • Sunrise ${skyData.sunriseLabel} • Sunset ${skyData.sunsetLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { showCountdownDialog = true }) {
                                Text("+ Countdown")
                            }
                        }
                        if (ws.countdowns.isNotEmpty() || !ws.nextMeetingDate.isNullOrBlank()) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            ws.nextMeetingDate?.let { nm ->
                                val daysLeft = runCatching { ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(nm)) }.getOrNull()
                                if (daysLeft != null) {
                                    Text("✈️ Next meeting ($nm): ${if (daysLeft >= 0) "$daysLeft days left" else "Passed"}", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            ws.countdowns.forEach { cd ->
                                val days = runCatching { ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(cd.targetIso)) }.getOrNull()
                                Text("${cd.emoji} ${cd.title} (${cd.targetIso})${days?.let { " — $it d" } ?: ""}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                "quick_bar" -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onOpenSearch,
                            modifier = Modifier.weight(1f).testTag("home_open_search_btn"),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Search", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = onOpenAi,
                            modifier = Modifier.weight(1f).testTag("home_open_ai_btn"),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("AI Spark", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = onOpenCalmStudio,
                            modifier = Modifier.weight(1f).testTag("home_open_calm_btn"),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Filled.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Calm", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }

                "wake_studio" -> {
                    WakeAlarmStudioCard(
                        viewer = viewer,
                        partner = partner,
                        streaks = raw.wakeStreaks,
                        alarms = raw.wakeAlarms,
                        onSendWakeAlarm = { eventType, targetTime, tone, note ->
                            viewModel.sendWakeAlarmWithSync(viewer, partner, eventType, targetTime, tone, note)
                        },
                        onCheckInMorningWake = {
                            viewModel.checkInMorningWakeWithSync(viewer)
                        },
                        onSnooze = { id ->
                            repo.snoozeWakeAlarm(id)
                        },
                        onAcknowledge = { id ->
                            viewModel.resolveWakeWithStreakSync(id, acknowledge = true, actor = viewer)
                        }
                    )
                }

                "mood_affection" -> {
                    val myPresence = raw.presence[viewer] ?: PartnerPresenceState(viewer)
                    val partnerPresence = raw.presence[partner] ?: PartnerPresenceState(partner)
                    val partnerConsent = raw.consents[partner] ?: ConsentSettings()

                    WarmElevatedCard {
                        SectionHeader(
                            title = "Mood & Affection",
                            subtitle = if (partnerConsent.moodVisibility) {
                                "${partner.displayName}: ${partnerPresence.moods.joinToString()} (${partnerPresence.weather}) • ${partnerPresence.availability}"
                            } else {
                                "${partner.displayName}'s mood visibility is private"
                            }
                        )
                        Spacer(Modifier.height(10.dp))

                        Text("Send a gentle ping", style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.height(6.dp))
                        val gestures = listOf(
                            Triple("kiss", "Kiss", "💋"),
                            Triple("hug", "Hug", "🫂"),
                            Triple("squeeze", "Hand Squeeze", "🫶"),
                            Triple("thinking", "Thinking of you", "💭"),
                            Triple("tea", "Mint Tea", "🫖"),
                            Triple("morning", "Sbah l-khir", "☀️"),
                            Triple("night", "Tsbah 3la khir", "🌙")
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(gestures) { (id, label, emoji) ->
                                AssistChip(
                                    onClick = {
                                        repo.sendAffection(viewer, id, label, emoji)
                                        viewModel.showBanner("$emoji Sent $label to ${partner.displayName}")
                                    },
                                    label = { Text("$emoji $label") },
                                    modifier = Modifier.testTag("affection_$id")
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text("Your mood right now", style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("happy" to "😊 Happy", "calm" to "🌿 Calm", "tired" to "😴 Tired", "missed" to "🥺 Missing you", "focused" to "💻 Focused", "grateful" to "🤲 Grateful")) { (key, label) ->
                                val active = key in myPresence.moods
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        repo.updatePresence(viewer, myPresence.copy(moods = listOf(key)))
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = moodNote,
                                onValueChange = { moodNote = it },
                                label = { Text("Quick status note") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = {
                                repo.updatePresence(viewer, myPresence.copy(note = moodNote))
                                viewModel.showBanner("Status note updated.")
                            }) {
                                Text("Update")
                            }
                        }
                    }
                }

                "live_widget" -> {
                    val incoming = raw.widgets[partner]
                    val outgoing = raw.widgets[viewer]
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(
                            title = "Live Widget Studio",
                            subtitle = "Send live notes, doodles, stickers, water the plant & shake hearts"
                        )
                        if (incoming != null) {
                            PartnerWidgetPreviewCard(
                                widget = incoming,
                                isIncoming = true,
                                viewer = viewer,
                                onWaterPlant = { repo.interactWithPartnerWidget(viewer, partner, "water_plant") },
                                onTapHeartJar = { repo.interactWithPartnerWidget(viewer, partner, "heart_jar") },
                                onToggleMute = { repo.interactWithPartnerWidget(viewer, partner, "toggle_mute") },
                                onReact = { em -> repo.interactWithPartnerWidget(viewer, partner, "react", em) },
                                onReply = { txt -> repo.interactWithPartnerWidget(viewer, partner, "reply", txt) }
                            )
                        }
                        if (outgoing != null) {
                            PartnerWidgetPreviewCard(
                                widget = outgoing,
                                isIncoming = false,
                                viewer = viewer,
                                onWaterPlant = { repo.interactWithPartnerWidget(viewer, viewer, "water_plant") },
                                onTapHeartJar = { repo.interactWithPartnerWidget(viewer, viewer, "heart_jar") },
                                onToggleMute = {},
                                onReact = {},
                                onReply = {},
                                onOpenEditor = { showWidgetEditor = true }
                            )
                        }
                    }
                }

                "journey" -> {
                    val unlockedMax = raw.chapterProgress.filterValues { it.isUnlocked }.keys.maxOrNull() ?: 1
                    WarmElevatedCard(onClick = { onOpenChapter(unlockedMax) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.chapter_cover_journey),
                                contentDescription = "50-chapter adventure",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("50-Chapter Adventure", style = MaterialTheme.typography.titleMedium)
                                Text("Active: Chapter $unlockedMax of 50 • 1,540 prompts", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            FilledTonalButton(onClick = onOpenPlay, modifier = Modifier.testTag("home_open_play_btn")) {
                                Text("Explore")
                            }
                        }
                    }
                }

                "distance_checkin" -> {
                    val myConsent = raw.consents[viewer] ?: ConsentSettings()
                    WarmElevatedCard {
                        SectionHeader(
                            title = "Distance, Safety & Co-Study",
                            subtitle = "Opt-in only GPS Haversine math & real check-ins"
                        )
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (uiState.authorizedDistance.available) uiState.authorizedDistance.formatted else "Distance Locked",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (uiState.authorizedDistance.available) "Consent-verified real Haversine distance" else uiState.authorizedDistance.formatted,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FilledTonalButton(
                                    onClick = {
                                        if (!myConsent.gpsDistance && !myConsent.gpsMap) {
                                            repo.updateConsent(viewer, myConsent.copy(gpsDistance = true), "Enabled GPS distance sharing")
                                        }
                                        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                                        if (hasFine || hasCoarse) {
                                            viewModel.captureRealGpsLocation(context, viewer)
                                        } else {
                                            locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                                        }
                                    },
                                    modifier = Modifier.testTag("gps_update_btn")
                                ) {
                                    Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Share Fix")
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("arrived" to "🏡 Arrived Safe", "commute" to "🚗 On the Way", "home" to "🌙 Home Safely").forEach { (st, lbl) ->
                                OutlinedButton(
                                    onClick = {
                                        repo.postSafeCheckIn(viewer, st, lbl, checkInNote)
                                        checkInNote = ""
                                        viewModel.showBanner("Check-in posted: $lbl")
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(lbl, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                            }
                        }
                        raw.checkIns.firstOrNull()?.let { latest ->
                            Spacer(Modifier.height(6.dp))
                            Text("Latest check-in: ${latest.username.displayName} — ${latest.label}", style = MaterialTheme.typography.bodySmall)
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val countToPartner = raw.connection.thinkingOfYouCount[viewer] ?: 0
                            FilledTonalButton(
                                onClick = { repo.triggerThinkingOfYou(viewer) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("💭 Thinking ($countToPartner)")
                            }
                            OutlinedButton(
                                onClick = { repo.toggleFocusMode(viewer, "Quiet Co-Study") },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (raw.connection.focusActive) "🔕 End Focus" else "📚 Co-Study")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWidgetEditor) {
        val currentWidget = raw.widgets[viewer] ?: PartnerWidget("widget_${viewer.id}", viewer, partner, "Thinking of you")
        LiveWidgetEditorDialog(
            initial = currentWidget,
            onDismiss = { showWidgetEditor = false },
            onRestoreRevision = { rev -> repo.interactWithPartnerWidget(viewer, viewer, "restore_rev", rev.toString()) },
            onSave = { title, type, bgId, text, stickers, strokes, secretText ->
                repo.updateWidget(viewer, title, type, bgId, text, stickers, strokes, secretText)
                viewModel.showBanner("Live Widget pushed to ${partner.displayName}!")
            }
        )
    }

    if (showDatesDialog) {
        EditDatesDialog(
            ws = ws,
            viewer = viewer,
            onDismiss = { showDatesDialog = false },
            onSave = { nick, start, first, next, anniv, tz ->
                repo.updateWorkspaceDates(nick, start, first, next, anniv, viewer to tz)
                showDatesDialog = false
            }
        )
    }

    if (showCountdownDialog) {
        AddCountdownDialog(
            onDismiss = { showCountdownDialog = false },
            onSave = { title, date, emoji ->
                repo.addCountdown(viewer, title, date, emoji)
                showCountdownDialog = false
            }
        )
    }
}

@Composable
private fun EditDatesDialog(
    ws: WorkspaceConfig,
    viewer: PartnerUsername,
    onDismiss: () -> Unit,
    onSave: (String, String?, String?, String?, String?, String) -> Unit
) {
    var nick by remember { mutableStateOf(ws.coupleNickname) }
    var start by remember { mutableStateOf(ws.relationshipStartDate.orEmpty()) }
    var first by remember { mutableStateOf(ws.firstMeetingDate.orEmpty()) }
    var next by remember { mutableStateOf(ws.nextMeetingDate.orEmpty()) }
    var anniv by remember { mutableStateOf(ws.anniversaryDate.orEmpty()) }
    var tz by remember { mutableStateOf(ws.perUserTimezone[viewer] ?: "Africa/Casablanca") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Authentic Dates & Timezone") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(nick, { nick = it }, label = { Text("Couple Title") }, singleLine = true)
                OutlinedTextField(start, { start = it }, label = { Text("Relationship Start (YYYY-MM-DD)") }, singleLine = true)
                OutlinedTextField(first, { first = it }, label = { Text("First Meeting (YYYY-MM-DD)") }, singleLine = true)
                OutlinedTextField(next, { next = it }, label = { Text("Next Meeting (YYYY-MM-DD)") }, singleLine = true)
                OutlinedTextField(anniv, { anniv = it }, label = { Text("Anniversary (YYYY-MM-DD)") }, singleLine = true)
                OutlinedTextField(tz, { tz = it }, label = { Text("${viewer.displayName} Timezone") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    nick,
                    start.ifBlank { null },
                    first.ifBlank { null },
                    next.ifBlank { null },
                    anniv.ifBlank { null },
                    tz.ifBlank { "Africa/Casablanca" }
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddCountdownDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now().plusDays(14).toString()) }
    var emoji by remember { mutableStateOf("✨") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Couple Countdown") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Milestone Title") }, singleLine = true)
                OutlinedTextField(date, { date = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true)
                OutlinedTextField(emoji, { emoji = it }, label = { Text("Emoji") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title, date, emoji) }, enabled = title.isNotBlank()) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
