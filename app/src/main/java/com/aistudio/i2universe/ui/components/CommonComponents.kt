package com.aistudio.i2universe.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.aistudio.i2universe.R
import com.aistudio.i2universe.domain.LanguageCode
import com.aistudio.i2universe.domain.PartnerUsername
import com.aistudio.i2universe.ui.theme.WarmGold
import kotlin.math.sin

@Composable
fun PartnerAvatar(
    user: PartnerUsername,
    size: Dp = 44.dp,
    customUri: String? = null
) {
    val fallback = if (user == PartnerUsername.IDRISS) R.drawable.avatar_idriss else R.drawable.avatar_imane
    if (!customUri.isNullOrBlank()) {
        AsyncImage(
            model = customUri,
            contentDescription = "${user.displayName} avatar",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), CircleShape)
        )
    } else {
        Image(
            painter = painterResource(id = fallback),
            contentDescription = "${user.displayName} avatar",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), CircleShape)
        )
    }
}

@Composable
fun FloatingHeartsOverlay(enabled: Boolean, modifier: Modifier = Modifier) {
    if (!enabled) return
    val infinite = rememberInfiniteTransition(label = "floating_hearts")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing)),
        label = "phase"
    )
    val tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)
    Canvas(modifier = modifier.fillMaxSize()) {
        val seeds = listOf(0.12f, 0.31f, 0.54f, 0.77f, 0.9f)
        seeds.forEachIndexed { idx, xFrac ->
            val progress = (phase + idx * 0.21f) % 1f
            val y = size.height * (1f - progress)
            val x = size.width * xFrac + sin(progress * 6.28f + idx) * 18f
            val r = 6f + (idx % 3) * 4f
            drawCircle(color = tint, radius = r, center = Offset(x, y))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UniverseTopBar(
    viewer: PartnerUsername,
    lang: LanguageCode,
    darkTheme: Boolean,
    coins: Int,
    xp: Int,
    onSwitchPartner: (PartnerUsername) -> Unit,
    onSelectLanguage: (LanguageCode) -> Unit,
    onToggleDark: () -> Unit
) {
    var langExpanded by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 2.dp,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = "I2 Universe mark",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "I² Universe",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "🪙 $coins  •  ✨ $xp XP",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Instant 1-tap Idriss <-> Imane switcher
                FilledTonalButton(
                    onClick = { onSwitchPartner(viewer.partner()) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("partner_switch_button")
                ) {
                    PartnerAvatar(user = viewer, size = 22.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(viewer.displayName, style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Filled.SwapHoriz, contentDescription = "Switch partner profile", modifier = Modifier.size(16.dp))
                }

                Box {
                    OutlinedButton(
                        onClick = { langExpanded = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("language_picker_button")
                    ) {
                        Text(lang.label, style = MaterialTheme.typography.labelMedium)
                    }
                    DropdownMenu(
                        expanded = langExpanded,
                        onDismissRequest = { langExpanded = false }
                    ) {
                        LanguageCode.entries.forEach { code ->
                            DropdownMenuItem(
                                text = { Text(code.label) },
                                onClick = {
                                    langExpanded = false
                                    onSelectLanguage(code)
                                }
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onToggleDark,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("dark_theme_toggle")
                ) {
                    Icon(
                        imageVector = if (darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                        contentDescription = "Toggle light or dark theme"
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailing != null) trailing()
    }
}

@Composable
fun SubTabStrip(
    tabs: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        items(tabs, key = { it.first }) { (key, label) ->
            val active = key == selectedKey
            FilterChip(
                selected = active,
                onClick = { onSelect(key) },
                label = { Text(label, maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("subtab_$key")
            )
        }
    }
}

@Composable
fun WarmElevatedCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardMod = if (onClick != null) {
        modifier.fillMaxWidth().clickable(onClick = onClick)
    } else {
        modifier.fillMaxWidth()
    }
    Card(
        modifier = cardMod,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun PillBadge(text: String, color: Color = WarmGold.copy(alpha = 0.16f), textColor: Color = MaterialTheme.colorScheme.onSurface) {
    Surface(
        color = color,
        shape = RoundedCornerShape(50.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
