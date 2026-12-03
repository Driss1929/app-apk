package com.aistudio.i2universe.ui.components

import android.Manifest
import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.util.Rational
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aistudio.i2universe.domain.*
import kotlinx.coroutines.delay
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.File

@Composable
fun CoupleOsmMapCard(
    viewer: PartnerUsername,
    locations: Map<PartnerUsername, StoredLocationRecord?>,
    consents: Map<PartnerUsername, ConsentSettings>,
    lovePlaces: List<LoveMapPlace>
) {
    val context = LocalContext.current
    val partner = viewer.partner()
    val myConsent = consents[viewer] ?: ConsentSettings()
    val partnerConsent = consents[partner] ?: ConsentSettings()
    val myLoc = locations[viewer]
    val rawPartnerLoc = locations[partner]

    val partnerVisibleLoc = remember(rawPartnerLoc, partnerConsent) {
        if (rawPartnerLoc == null || (!partnerConsent.gpsMap && !partnerConsent.gpsDistance)) null
        else if (partnerConsent.gpsPrecision == "approximate") {
            val (sLat, sLng) = GeoEngine.snapApproximateCoords(rawPartnerLoc.lat, rawPartnerLoc.lng)
            rawPartnerLoc.copy(lat = sLat, lng = sLng, cityLabel = "${rawPartnerLoc.cityLabel ?: "Partner"} (~approx)")
        } else rawPartnerLoc
    }

    val centerGeo = remember(myLoc, partnerVisibleLoc, lovePlaces) {
        when {
            myLoc != null && partnerVisibleLoc != null -> {
                val (mLat, mLng) = GeoEngine.computeMidpoint(myLoc.lat, myLoc.lng, partnerVisibleLoc.lat, partnerVisibleLoc.lng)
                GeoPoint(mLat, mLng)
            }
            myLoc != null -> GeoPoint(myLoc.lat, myLoc.lng)
            partnerVisibleLoc != null -> GeoPoint(partnerVisibleLoc.lat, partnerVisibleLoc.lng)
            lovePlaces.isNotEmpty() -> GeoPoint(lovePlaces.first().lat, lovePlaces.first().lng)
            else -> GeoPoint(33.5731, -7.5898) // Casablanca default anchor
        }
    }

    LaunchedEffect(Unit) {
        val cfg = Configuration.getInstance()
        val cacheBase = File(context.cacheDir, "osmdroid").apply { mkdirs() }
        cfg.osmdroidBasePath = cacheBase
        cfg.osmdroidTileCache = File(cacheBase, "tiles").apply { mkdirs() }
        cfg.userAgentValue = context.packageName
    }

    WarmElevatedCard {
        SectionHeader("Map", "OpenStreetMap live pins, midpoint & travel ETA")
        Spacer(Modifier.height(8.dp))

        val mapViewRef = remember { mutableStateOf<MapView?>(null) }

        DisposableEffect(Unit) {
            onDispose {
                mapViewRef.value?.onDetach()
            }
        }

        AndroidView(
            factory = { ctx ->
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    controller.setZoom(if (myLoc != null || partnerVisibleLoc != null) 6.5 else 5.5)
                    controller.setCenter(centerGeo)
                    mapViewRef.value = this
                }
            },
            update = { mv ->
                mv.overlays.clear()
                myLoc?.takeIf { myConsent.gpsMap || myConsent.gpsDistance }?.let { loc ->
                    Marker(mv).apply {
                        position = GeoPoint(loc.lat, loc.lng)
                        title = "${viewer.displayName} (You)"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        mv.overlays.add(this)
                    }
                }
                partnerVisibleLoc?.let { loc ->
                    Marker(mv).apply {
                        position = GeoPoint(loc.lat, loc.lng)
                        title = "${partner.displayName}"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        mv.overlays.add(this)
                    }
                }
                if (myLoc != null && partnerVisibleLoc != null && (myConsent.gpsMap || myConsent.gpsDistance)) {
                    val (mLat, mLng) = GeoEngine.computeMidpoint(myLoc.lat, myLoc.lng, partnerVisibleLoc.lat, partnerVisibleLoc.lng)
                    Marker(mv).apply {
                        position = GeoPoint(mLat, mLng)
                        title = "Halfway Meeting Spot"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        mv.overlays.add(this)
                    }
                }
                lovePlaces.take(20).forEach { p ->
                    Marker(mv).apply {
                        position = GeoPoint(p.lat, p.lng)
                        title = "${p.title} (${p.city})"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        mv.overlays.add(this)
                    }
                }
                mv.controller.setCenter(centerGeo)
                mv.invalidate()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .clip(RoundedCornerShape(16.dp))
        )

        Spacer(Modifier.height(8.dp))
        if (myLoc != null && partnerVisibleLoc != null && (myConsent.gpsMap || myConsent.gpsDistance)) {
            val meters = GeoEngine.calculateHaversineMeters(myLoc.lat, myLoc.lng, partnerVisibleLoc.lat, partnerVisibleLoc.lng)
            val etaText = GeoEngine.estimateTravelSummary(meters)
            val (midLat, midLng) = GeoEngine.computeMidpoint(myLoc.lat, myLoc.lng, partnerVisibleLoc.lat, partnerVisibleLoc.lng)
            Text(
                text = "Distance: ${GeoEngine.formatDistance(meters)} • $etaText",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Halfway Coordinates: ${"%.3f".format(midLat)}, ${"%.3f".format(midLng)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Text(
                text = "Turn on location sharing in Care → Sharing, then refresh your location on Home to see distance, midpoint and travel time.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun ActiveCallStudioDialog(
    call: ActiveCallSignal,
    viewer: PartnerUsername,
    onEndCall: (Int) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
    var elapsedSec by remember(call.startedAtEpochMs) { mutableIntStateOf(0) }
    var micMuted by remember { mutableStateOf(false) }
    var speakerOn by remember { mutableStateOf(call.kind == "video") }
    var useFrontCamera by remember { mutableStateOf(true) }
    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val camPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        hasCameraPerm = ok
    }

    LaunchedEffect(call.kind) {
        if (call.kind == "video" && !hasCameraPerm) {
            camPermLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(call.startedAtEpochMs) {
        while (true) {
            delay(1000L)
            elapsedSec = ((System.currentTimeMillis() - call.startedAtEpochMs) / 1000L).toInt().coerceAtLeast(0)
        }
    }

    DisposableEffect(micMuted, speakerOn) {
        runCatching {
            audioManager?.mode = AudioManager.MODE_IN_COMMUNICATION
            audioManager?.isMicrophoneMute = micMuted
            @Suppress("DEPRECATION")
            audioManager?.isSpeakerphoneOn = speakerOn
        }
        onDispose {}
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                audioManager?.isMicrophoneMute = false
                @Suppress("DEPRECATION")
                audioManager?.isSpeakerphoneOn = false
                audioManager?.mode = AudioManager.MODE_NORMAL
            }
        }
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color(0xFF1A0F15),
            contentColor = Color.White,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (call.kind == "video") "📹 Cozy Video Room" else "📞 Private Audio Call",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FilledTonalButton(
                        onClick = {
                            val act = context.findActivity()
                            if (act != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                val params = PictureInPictureParams.Builder()
                                    .setAspectRatio(Rational(9, 16))
                                    .build()
                                runCatching { act.enterPictureInPictureMode(params) }
                            }
                        }
                    ) {
                        Icon(Icons.Filled.PictureInPictureAlt, contentDescription = "Picture in Picture", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PiP")
                    }
                }

                Text(
                    text = "${viewer.displayName} ↔ ${viewer.partner().displayName}",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "%02d:%02d • Hardware Mic/Speaker Active".format(elapsedSec / 60, elapsedSec % 60),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFFFFB5C9)
                )

                if (call.kind == "video" && hasCameraPerm) {
                    val controller = remember(context) { LifecycleCameraController(context) }
                    LaunchedEffect(useFrontCamera) {
                        controller.cameraSelector = if (useFrontCamera) {
                            CameraSelector.DEFAULT_FRONT_CAMERA
                        } else {
                            CameraSelector.DEFAULT_BACK_CAMERA
                        }
                    }
                    DisposableEffect(controller, lifecycleOwner) {
                        controller.bindToLifecycle(lifecycleOwner)
                        onDispose { controller.unbind() }
                    }
                    AndroidView(
                        factory = { ctx -> PreviewView(ctx).apply { this.controller = controller } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                }

                Text(
                    text = "Local audio routing, camera preview & PiP mode are active. Peer WebRTC media relay requires an external TURN server (not hosted).",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.7f)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { micMuted = !micMuted },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(if (micMuted) Color.White else Color.White.copy(alpha = 0.18f))
                    ) {
                        Icon(if (micMuted) Icons.Filled.MicOff else Icons.Filled.Mic, contentDescription = if (micMuted) "Unmute" else "Mute", tint = if (micMuted) Color.Black else Color.White)
                    }
                    IconButton(
                        onClick = { speakerOn = !speakerOn },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(if (speakerOn) Color.White else Color.White.copy(alpha = 0.18f))
                    ) {
                        Icon(Icons.Filled.VolumeUp, contentDescription = if (speakerOn) "Speaker on" else "Speaker off", tint = if (speakerOn) Color.Black else Color.White)
                    }
                    if (call.kind == "video") {
                        IconButton(
                            onClick = { useFrontCamera = !useFrontCamera },
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                        ) {
                            Icon(Icons.Filled.Cameraswitch, contentDescription = "Switch camera", tint = Color.White)
                        }
                    }
                    IconButton(
                        onClick = { onEndCall(elapsedSec) },
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFF3B30))
                    ) {
                        Icon(Icons.Filled.CallEnd, contentDescription = "End call", tint = Color.White)
                    }
                }
            }
        }
    }
}
