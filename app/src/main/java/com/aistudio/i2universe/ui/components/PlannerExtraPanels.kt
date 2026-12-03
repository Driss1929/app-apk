package com.aistudio.i2universe.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.i2universe.domain.DecisionItem
import com.aistudio.i2universe.domain.PartnerUsername
import com.aistudio.i2universe.domain.RamadanGoalItem
import com.aistudio.i2universe.domain.SavingsGoalItem
import com.aistudio.i2universe.domain.SubscriptionItem
import com.aistudio.i2universe.domain.SunCalc

@Composable
fun DecisionsProsConsCard(
    viewer: PartnerUsername,
    decisions: List<DecisionItem>,
    onAddDecision: (title: String, prosCsv: String, consCsv: String) -> Unit,
    onVote: (decisionId: Long, vote: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var pros by remember { mutableStateOf("") }
    var cons by remember { mutableStateOf("") }

    WarmElevatedCard {
        SectionHeader("Shared Decisions & Pros/Cons", "Weigh big choices calmly together")
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(title, { title = it }, label = { Text("Decision Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(pros, { pros = it }, label = { Text("Pros (comma separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(cons, { cons = it }, label = { Text("Cons (comma separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { onAddDecision(title, pros, cons); title = ""; pros = ""; cons = "" },
            enabled = title.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Create Decision Board") }

        decisions.take(5).forEach { d ->
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(d.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (d.pros.isNotEmpty()) Text("✅ Pros: ${d.pros.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                    if (d.cons.isNotEmpty()) Text("⚠️ Cons: ${d.cons.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("yes" to "👍 Yes", "discuss" to "💬 Discuss", "wait" to "⏳ Wait").forEach { (v, lbl) ->
                            val picked = d.votes[viewer] == v
                            if (picked) {
                                Button(onClick = { onVote(d.id, v) }, modifier = Modifier.weight(1f)) {
                                    Text(lbl, style = MaterialTheme.typography.labelSmall)
                                }
                            } else {
                                OutlinedButton(onClick = { onVote(d.id, v) }, modifier = Modifier.weight(1f)) {
                                    Text(lbl, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                    if (d.votes.isNotEmpty()) {
                        Text(
                            text = "Votes: " + d.votes.entries.joinToString(" · ") { "${it.key.displayName}: ${it.value}" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SubscriptionsAndSavingsCard(
    viewer: PartnerUsername,
    subscriptions: List<SubscriptionItem>,
    savingsGoals: List<SavingsGoalItem>,
    onAddSubscription: (name: String, amountMad: Double, renewalDate: String) -> Unit,
    onAddSavingsGoal: (title: String, targetMad: Double) -> Unit,
    onContributeGoal: (goalId: Long, amountMad: Double) -> Unit
) {
    var subName by remember { mutableStateOf("") }
    var subAmt by remember { mutableStateOf("") }
    var subRenewal by remember { mutableStateOf("1st of month") }
    var goalTitle by remember { mutableStateOf("") }
    var goalTarget by remember { mutableStateOf("") }
    var madInput by remember { mutableStateOf("100") }

    val madAmount = madInput.toDoubleOrNull() ?: 0.0

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WarmElevatedCard {
            SectionHeader("MAD Currency Quick Converter", "Approximate MAD ↔ EUR ↔ USD helper")
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(madInput, { madInput = it }, label = { Text("Amount in MAD (DH)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Text(
                text = "≈ ${"%.2f".format(madAmount * 0.092)} EUR  •  ≈ ${"%.2f".format(madAmount * 0.10)} USD",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        WarmElevatedCard {
            SectionHeader("Shared Savings Goals", "Save together for trips, home, or gifts")
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(goalTitle, { goalTitle = it }, label = { Text("Goal") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(goalTarget, { goalTarget = it }, label = { Text("Target MAD") }, singleLine = true, modifier = Modifier.width(120.dp))
            }
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = {
                    val t = goalTarget.toDoubleOrNull() ?: 0.0
                    if (t > 0) {
                        onAddSavingsGoal(goalTitle, t)
                        goalTitle = ""; goalTarget = ""
                    }
                },
                enabled = goalTitle.isNotBlank() && (goalTarget.toDoubleOrNull() ?: 0.0) > 0,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Create Savings Goal") }

            savingsGoals.forEach { g ->
                Spacer(Modifier.height(10.dp))
                val pct = (g.savedMad / g.targetMad).toFloat().coerceIn(0f, 1f)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${g.emoji} ${g.title}", style = MaterialTheme.typography.titleSmall)
                    Text("${g.savedMad.toInt()} / ${g.targetMad.toInt()} MAD", style = MaterialTheme.typography.labelMedium)
                }
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { onContributeGoal(g.id, 100.0) }) { Text("+100 MAD") }
                    OutlinedButton(onClick = { onContributeGoal(g.id, 500.0) }) { Text("+500 MAD") }
                }
            }
        }

        WarmElevatedCard {
            SectionHeader("Shared Subscriptions Tracker")
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(subName, { subName = it }, label = { Text("Service") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(subAmt, { subAmt = it }, label = { Text("MAD/mo") }, singleLine = true, modifier = Modifier.width(105.dp))
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(subRenewal, { subRenewal = it }, label = { Text("Renewal") }, singleLine = true, modifier = Modifier.weight(1f))
                Button(
                    onClick = {
                        val a = subAmt.toDoubleOrNull() ?: 0.0
                        if (a > 0) {
                            onAddSubscription(subName, a, subRenewal)
                            subName = ""; subAmt = ""
                        }
                    },
                    enabled = subName.isNotBlank() && (subAmt.toDoubleOrNull() ?: 0.0) > 0
                ) { Text("Track") }
            }
            subscriptions.forEach { s ->
                Text(
                    "🔄 ${s.name} — ${s.amountMad.toInt()} MAD (${s.renewalDate}) · ${s.paidBy.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}

@Composable
fun RamadanModeCard(
    viewer: PartnerUsername,
    ramadanEnabled: Boolean,
    goals: List<RamadanGoalItem>,
    onToggleRamadanMode: (Boolean) -> Unit,
    onAddGoal: (String) -> Unit,
    onToggleGoal: (Long) -> Unit
) {
    val sky = remember { SunCalc.computeCitySky(33.5731, -7.5898, 1) }
    var goalText by remember { mutableStateOf("") }

    WarmElevatedCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("🌙 Ramadan & Spiritual Companion", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Solar window (Casablanca): Dawn ~${sky.sunriseLabel} · Sunset / Maghrib ~${sky.sunsetLabel}", style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = ramadanEnabled, onCheckedChange = onToggleRamadanMode)
        }
        if (ramadanEnabled) {
            Spacer(Modifier.height(8.dp))
            Text("${sky.moonEmoji} Moon Phase: ${sky.moonPhaseName} (${sky.moonIlluminationPct}% lit)", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(goalText, { goalText = it }, label = { Text("Add Ramadan / Eid intention") }, singleLine = true, modifier = Modifier.weight(1f))
                Button(onClick = { onAddGoal(goalText); goalText = "" }, enabled = goalText.isNotBlank()) { Text("Add") }
            }
            goals.forEach { g ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    Checkbox(checked = g.completed, onCheckedChange = { onToggleGoal(g.id) })
                    Text("${g.title} (${g.ownerUsername.displayName})", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun DarijaPhrasebookCard() {
    val phrases = listOf(
        Triple("Sbah l-khir", "Good morning / Bonjour", "صباح الخير"),
        Triple("Tsbah 3la khir", "Good night / Bonne nuit", "تصبح على خير"),
        Triple("Twahechtek bzaf", "I miss you so much", "توحشتك بزاف"),
        Triple("Allah yhfdek liya", "May God protect you for me", "الله يحفظك ليا"),
        Triple("Ncharbo atay?", "Shall we drink mint tea?", "نشربو أتاي؟"),
        Triple("Bsahtek!", "Enjoy / Blessings to you!", "بصحتك")
    )
    WarmElevatedCard {
        SectionHeader("Darija ↔ EN ↔ FR Phrasebook", "Essential Moroccan expressions for everyday warmth")
        Spacer(Modifier.height(8.dp))
        phrases.forEach { (darija, enFr, arabic) ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(darija, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                    Text(enFr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(arabic, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
