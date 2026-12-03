package com.aistudio.i2universe.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.aistudio.i2universe.domain.GeoEngine
import com.aistudio.i2universe.ui.viewmodel.UniverseUiState
import com.aistudio.i2universe.ui.viewmodel.UniverseViewModel
import kotlinx.coroutines.delay

@Composable
fun ConnectionWellnessDialog(
    uiState: UniverseUiState,
    viewModel: UniverseViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val hapticsEnabled = uiState.raw.workspace.hapticsEnabled
    val viewer = uiState.viewer
    val partner = uiState.partner

    // Pomodoro Timer State (25m / 5m)
    var pomoRunning by remember { mutableStateOf(false) }
    var isBreak by remember { mutableStateOf(false) }
    var pomoSecondsLeft by remember { mutableIntStateOf(25 * 60) }

    LaunchedEffect(pomoRunning) {
        while (pomoRunning && pomoSecondsLeft > 0) {
            delay(1000L)
            pomoSecondsLeft--
        }
        if (pomoRunning && pomoSecondsLeft == 0) {
            pomoRunning = false
            isBreak = !isBreak
            pomoSecondsLeft = if (isBreak) 5 * 60 else 25 * 60
        }
    }

    // 4-7-8 Breathing State
    var breathingActive by remember { mutableStateOf(false) }
    var breathPhase by remember { mutableStateOf("Tap Start") }
    var breathScaleTarget by remember { mutableStateOf(0.55f) }
    LaunchedEffect(breathingActive) {
        if (!breathingActive) {
            breathPhase = "Tap Start"
            breathScaleTarget = 0.55f
            return@LaunchedEffect
        }
        while (breathingActive) {
            breathPhase = "Inhale slowly (4s)"
            breathScaleTarget = 1.0f
            delay(4000L)
            breathPhase = "Hold calm (7s)"
            delay(7000L)
            breathPhase = "Exhale gently (8s)"
            breathScaleTarget = 0.45f
            delay(8000L)
        }
    }
    val breathScale by animateFloatAsState(
        targetValue = breathScaleTarget,
        animationSpec = tween(durationMillis = if (breathPhase.startsWith("Exhale")) 7800 else 3800),
        label = "breath_scale"
    )

    // Real SensorManager Love Radar Compass
    val myLoc = uiState.raw.locations[viewer]
    val partnerLoc = uiState.raw.locations[partner]
    val partnerConsent = uiState.raw.consents[partner]
    val radarAllowed = myLoc != null && partnerLoc != null &&
        (partnerConsent?.gpsDistance == true || partnerConsent?.gpsMap == true)
    val azimuth by rememberCompassAzimuth(enabled = radarAllowed)
    val targetBearing = if (radarAllowed && myLoc != null && partnerLoc != null) {
        GeoEngine.calculateBearingDegrees(myLoc.lat, myLoc.lng, partnerLoc.lat, partnerLoc.lng)
    } else 0f
    val relativeAngle = (targetBearing - azimuth + 360f) % 360f

    // Shared Touch Haptic Pad
    var touchingPad by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(26.dp), modifier = Modifier.fillMaxWidth().heightIn(max = 650.dp)) {
            Column(
                modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Connection & Calm Studio", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close") }
                }

                // 1. Synchronized Pomodoro Timer
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(if (isBreak) "Cozy Break Timer" else "Shared Focus Pomodoro", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        val min = pomoSecondsLeft / 60
                        val sec = pomoSecondsLeft % 60
                        Text("%02d:%02d".format(min, sec), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { pomoRunning = !pomoRunning }) {
                                Text(if (pomoRunning) "Pause" else "Start")
                            }
                            OutlinedButton(onClick = {
                                pomoRunning = false
                                isBreak = !isBreak
                                pomoSecondsLeft = if (isBreak) 5 * 60 else 25 * 60
                            }) {
                                Text(if (isBreak) "25m Focus" else "5m Break")
                            }
                        }
                    }
                }

                // 2. Simultaneous Touch & Heartbeat Haptics
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (touchingPad) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(hapticsEnabled) {
                            detectTapGestures(
                                onPress = {
                                    touchingPad = true
                                    triggerHeartbeatHaptic(context, hapticsEnabled)
                                    viewModel.repo.triggerThinkingOfYou(viewer)
                                    tryAwaitRelease()
                                    touchingPad = false
                                }
                            )
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                        Text("Shared Heartbeat Touch Pad", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            if (touchingPad) "Sending warm heartbeat vibration 💓" else "Press & hold to send a haptic heartbeat touch to ${partner.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // 3. 4-7-8 Guided Breathing Exercise
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.SelfImprovement, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Shared 4-7-8 Breathing", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier.size(110.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size((100 * breathScale).dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), CircleShape)
                            )
                            Text(breathPhase, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                        }
                        Button(onClick = { breathingActive = !breathingActive }) {
                            Text(if (breathingActive) "Stop Breathing Guide" else "Start Calm Session")
                        }
                    }
                }

                // 4. Love Radar Compass
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Explore, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Love Radar Compass", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        if (!radarAllowed) {
                            Text(
                                "Requires both partners' GPS fixes + ${partner.displayName}'s location sharing permission.",
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            val primaryColor = MaterialTheme.colorScheme.primary
                            val trackColor = MaterialTheme.colorScheme.outlineVariant
                            Canvas(modifier = Modifier.size(110.dp)) {
                                drawCircle(color = trackColor, radius = size.minDimension / 2f)
                                rotate(degrees = relativeAngle, pivot = center) {
                                    drawLine(
                                        color = primaryColor,
                                        start = Offset(center.x, center.y + 16f),
                                        end = Offset(center.x, 14f),
                                        strokeWidth = 10f,
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                            Text(
                                "Heading ${relativeAngle.toInt()}° toward ${partner.displayName} · ${uiState.authorizedDistance.formatted}",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }
    }
}
