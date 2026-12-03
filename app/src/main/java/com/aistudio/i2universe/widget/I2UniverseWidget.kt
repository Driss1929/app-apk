package com.aistudio.i2universe.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.aistudio.i2universe.MainActivity
import com.aistudio.i2universe.data.AppDatabase
import com.aistudio.i2universe.domain.PartnerUsername
import com.aistudio.i2universe.domain.UniverseState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class I2UniverseWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = I2UniverseWidget()
}

class I2UniverseWidget : GlanceAppWidget() {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = withContext(Dispatchers.IO) {
            runCatching {
                val snap = AppDatabase.getInstance(context).universeDao().getSnapshot()
                if (snap != null) json.decodeFromString<UniverseState>(snap.stateJson) else UniverseState()
            }.getOrDefault(UniverseState())
        }

        provideContent {
            CoupleWidgetContent(state)
        }
    }

    @Composable
    private fun CoupleWidgetContent(state: UniverseState) {
        val ws = state.workspace
        val viewer = state.activeViewer
        val partner = viewer.partner()
        val partnerWidget = state.widgets[partner]
        val daysTogether = ws.relationshipStartDate?.let { start ->
            runCatching { ChronoUnit.DAYS.between(LocalDate.parse(start), LocalDate.now()) }.getOrNull()
        }
        val bg = ColorProvider(Color(0xFFFCF8F7))
        val accent = ColorProvider(Color(0xFF7A1C3D))
        val ink = ColorProvider(Color(0xFF28161E))
        val subtle = ColorProvider(Color(0xFF6E5D68))

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(bg)
                .cornerRadius(20.dp)
                .padding(14.dp)
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.Top,
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "I² • ${ws.coupleNickname}",
                    style = TextStyle(color = accent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                )
            }
            Spacer(GlanceModifier.height(4.dp))
            Text(
                text = daysTogether?.let { "$it days together • 🔥 ${state.wakeStreaks.mutualStreak}d streak" }
                    ?: "🔥 ${state.wakeStreaks.mutualStreak}d mutual wake streak",
                style = TextStyle(color = subtle, fontSize = 11.sp)
            )
            Spacer(GlanceModifier.height(8.dp))
            Text(
                text = partnerWidget?.textContent?.ifBlank { partnerWidget.title }
                    ?: "Tap to open your sanctuary",
                style = TextStyle(color = ink, fontWeight = FontWeight.Medium, fontSize = 13.sp),
                maxLines = 2
            )
            Spacer(GlanceModifier.height(6.dp))
            val petLine = if (state.pet.adopted) "🦊 ${state.pet.name} Lv.${state.pet.level}" else "💌 Tap to send love"
            Text(
                text = petLine,
                style = TextStyle(color = accent, fontSize = 11.sp)
            )
        }
    }
}

suspend fun refreshUniverseGlanceWidgets(context: Context) {
    runCatching {
        I2UniverseWidget().updateAll(context)
    }
}
