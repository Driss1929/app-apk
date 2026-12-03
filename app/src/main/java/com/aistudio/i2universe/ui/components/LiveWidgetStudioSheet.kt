package com.aistudio.i2universe.ui.components

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.aistudio.i2universe.domain.PartnerUsername
import com.aistudio.i2universe.domain.PartnerWidget
import com.aistudio.i2universe.domain.StrokePoint

private val widgetGradients = listOf(
    "burgundy" to listOf(Color(0xFF7A1C3D), Color(0xFFB83B66)),
    "plum" to listOf(Color(0xFF421C4D), Color(0xFF83488C)),
    "sunset" to listOf(Color(0xFFA64A2E), Color(0xFFE08B52)),
    "ocean" to listOf(Color(0xFF174F6E), Color(0xFF2B8899)),
    "cedar" to listOf(Color(0xFF1A4F38), Color(0xFF468A67)),
    "midnight" to listOf(Color(0xFF171222), Color(0xFF3E2D59))
)

fun widgetGradientFor(id: String): Brush {
    val pair = widgetGradients.firstOrNull { it.first == id } ?: widgetGradients.first()
    return Brush.linearGradient(pair.second)
}

@Composable
fun PartnerWidgetPreviewCard(
    widget: PartnerWidget,
    isIncoming: Boolean,
    viewer: PartnerUsername,
    onWaterPlant: () -> Unit,
    onTapHeartJar: () -> Unit,
    onToggleMute: () -> Unit,
    onReact: (String) -> Unit,
    onReply: (String) -> Unit,
    onOpenEditor: (() -> Unit)? = null
) {
    var revealedSecret by remember(widget.id, widget.revision) { mutableStateOf(false) }
    var replyText by remember { mutableStateOf("") }

    Surface(
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(widgetGradientFor(widget.backgroundId))
    ) {
        Column(
            modifier = Modifier
                .background(widgetGradientFor(widget.backgroundId))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PartnerAvatar(user = widget.senderUsername, size = 32.dp)
                    Column {
                        Text(
                            text = if (isIncoming) "${widget.senderUsername.displayName}'s Live Widget" else "Your Widget to ${widget.recipientUsername.displayName}",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                        Text(
                            text = "${widget.title} • Rev #${widget.revision}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (isIncoming) {
                        IconButton(onClick = onToggleMute, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = if (widget.mutedByRecipient) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Toggle widget mute",
                                tint = Color.White
                            )
                        }
                    } else if (onOpenEditor != null) {
                        FilledTonalButton(
                            onClick = onOpenEditor,
                            modifier = Modifier.testTag("open_widget_editor_btn")
                        ) {
                            Icon(Icons.Filled.Brush, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }

            if (widget.textContent.isNotBlank()) {
                Text(
                    text = widget.textContent,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White
                )
            }

            if (widget.strokes.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                ) {
                    WidgetStrokesCanvas(strokes = widget.strokes, modifier = Modifier.fillMaxSize())
                }
            }

            if (widget.stickers.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    widget.stickers.forEach { st ->
                        Text(text = st, style = MaterialTheme.typography.headlineSmall)
                    }
                }
            }

            if (widget.secretHiddenText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.25f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { revealedSecret = !revealedSecret }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (revealedSecret) widget.secretHiddenText else "✨ Tap to reveal secret scratch note",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier
                        .weight(1f)
                        .clickable(role = Role.Button, onClick = onWaterPlant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Spa, contentDescription = "Water shared plant", tint = Color(0xFFB6F2C9), modifier = Modifier.size(18.dp))
                        Text("Plant ${widget.plantGrowth}%", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier
                        .weight(1f)
                        .clickable(role = Role.Button, onClick = onTapHeartJar)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Favorite, contentDescription = "Add heart to jar", tint = Color(0xFFFFB5C9), modifier = Modifier.size(18.dp))
                        Text("Heart Jar: ${widget.heartJarCount}", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (isIncoming) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("❤️", "🥹", "🫖", "🌙").forEach { em ->
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier
                                .size(38.dp)
                                .clickable(role = Role.Button) { onReact(em) }
                        ) {
                            Box(contentAlignment = Alignment.Center) { Text(em) }
                        }
                    }
                }
                // Reply gets its own row so the field has room to type.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        placeholder = { Text("Quick note...", color = Color.White.copy(alpha = 0.7f)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color.White.copy(alpha = 0.8f),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (replyText.isNotBlank()) {
                                onReply(replyText)
                                replyText = ""
                            }
                        },
                        enabled = replyText.isNotBlank()
                    ) {
                        Text("Send")
                    }
                }
                if (widget.replies.isNotEmpty()) {
                    val last = widget.replies.last()
                    Text(
                        text = "${last.username.displayName}: ${last.text}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }
        }
    }
}

@Composable
fun WidgetStrokesCanvas(strokes: List<StrokePoint>, modifier: Modifier = Modifier) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Canvas(modifier = modifier) {
            if (strokes.isEmpty()) return@Canvas
            var currentPath: Path? = null
            var currentColor = Color.White
            var currentWidth = 6f
            strokes.forEach { pt ->
                val x = pt.x * size.width
                val y = pt.y * size.height
                if (pt.isNewStroke || currentPath == null) {
                    currentPath?.let { drawPath(it, color = currentColor, style = Stroke(width = currentWidth, cap = StrokeCap.Round)) }
                    currentPath = Path().apply { moveTo(x, y) }
                    currentColor = Color(pt.colorHex)
                    currentWidth = pt.size
                } else {
                    currentPath?.lineTo(x, y)
                }
            }
            currentPath?.let { drawPath(it, color = currentColor, style = Stroke(width = currentWidth, cap = StrokeCap.Round)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveWidgetEditorDialog(
    initial: PartnerWidget,
    onDismiss: () -> Unit,
    onRestoreRevision: (Int) -> Unit,
    onSave: (
        title: String,
        type: String,
        bgId: String,
        text: String,
        stickers: List<String>,
        strokes: List<StrokePoint>,
        secretText: String
    ) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var bgId by remember { mutableStateOf(initial.backgroundId) }
    var text by remember { mutableStateOf(initial.textContent) }
    var secretText by remember { mutableStateOf(initial.secretHiddenText) }
    var stickers by remember { mutableStateOf(initial.stickers) }
    var strokes by remember { mutableStateOf(initial.strokes) }
    var brushColor by remember { mutableStateOf(0xFFFFFFFFL) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Live Partner Widget Studio", style = MaterialTheme.typography.headlineSmall)

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Widget Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Note for Partner") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = secretText,
                onValueChange = { secretText = it },
                label = { Text("Optional Secret Scratch Message") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Theme Backdrop", style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(widgetGradients) { (id, cols) ->
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(cols))
                            .border(
                                width = if (bgId == id) 3.dp else 1.dp,
                                color = if (bgId == id) MaterialTheme.colorScheme.primary else Color.White,
                                shape = CircleShape
                            )
                            .clickable(role = Role.Button) { bgId = id }
                    )
                }
            }

            Text("Stickers", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("🫖", "🌙", "🌹", "🫶", "✨", "🧿").forEach { st ->
                    val selected = st in stickers
                    FilterChip(
                        selected = selected,
                        onClick = {
                            stickers = if (selected) stickers - st else (stickers + st).takeLast(5)
                        },
                        label = { Text(st) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Freehand Doodle Canvas", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0xFFFFFFFFL, 0xFFFFD1DC, 0xFFFFE082, 0xFF80CBC4).forEach { cHex ->
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(cHex))
                                .border(2.dp, if (brushColor == cHex) MaterialTheme.colorScheme.primary else Color.Gray, CircleShape)
                                .clickable(role = Role.Button) { brushColor = cHex }
                        )
                    }
                    IconButton(
                        onClick = {
                            val lastNew = strokes.indexOfLast { it.isNewStroke }
                            strokes = if (lastNew >= 0) strokes.take(lastNew) else emptyList()
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo stroke")
                    }
                    IconButton(onClick = { strokes = emptyList() }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Clear, contentDescription = "Clear drawing")
                    }
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(widgetGradientFor(bgId))
                        .pointerInput(brushColor) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val nx = (offset.x / size.width).coerceIn(0f, 1f)
                                    val ny = (offset.y / size.height).coerceIn(0f, 1f)
                                    strokes = strokes + StrokePoint(nx, ny, brushColor, 7f, true)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val nx = (change.position.x / size.width).coerceIn(0f, 1f)
                                    val ny = (change.position.y / size.height).coerceIn(0f, 1f)
                                    strokes = strokes + StrokePoint(nx, ny, brushColor, 7f, false)
                                }
                            )
                        }
                ) {
                    WidgetStrokesCanvas(strokes = strokes, modifier = Modifier.fillMaxSize())
                }
            }

            if (initial.revisions.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(initial.revisions.take(4)) { rev ->
                        AssistChip(
                            onClick = {
                                onRestoreRevision(rev.revision)
                                onDismiss()
                            },
                            label = { Text("Restore #${rev.revision}") },
                            leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onSave(title, "drawing", bgId, text, stickers, strokes, secretText)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("save_widget_btn")
            ) {
                Text("Push Live Widget to Partner")
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
