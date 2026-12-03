package com.aistudio.i2universe.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.aistudio.i2universe.domain.ConsentSettings
import com.aistudio.i2universe.domain.PartnerUsername
import com.aistudio.i2universe.firebase.AiUiState
import com.aistudio.i2universe.ui.viewmodel.UniverseUiState
import com.aistudio.i2universe.ui.viewmodel.UniverseViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiCompanionDialog(
    uiState: UniverseUiState,
    viewModel: UniverseViewModel,
    onDismiss: () -> Unit
) {
    val viewer = uiState.viewer
    val partner = uiState.partner
    val consent = uiState.raw.consents[viewer] ?: ConsentSettings()
    var customPrompt by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("I² AI Companion", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }

                // Explicit Consent Gate
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Optional Gemini AI Consent", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Disabled by default. Turn on to send chosen prompts via Firebase AI Logic.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = consent.aiAssistant,
                            onCheckedChange = { enabled ->
                                viewModel.repo.updateConsent(
                                    viewer,
                                    consent.copy(aiAssistant = enabled),
                                    if (enabled) "AI Assistant opted in" else "AI Assistant paused"
                                )
                            },
                            modifier = Modifier.testTag("ai_consent_switch")
                        )
                    }
                }

                if (consent.aiAssistant) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AssistChip(
                            onClick = {
                                viewModel.requestAiStructuredDateIdea(
                                    "Mode: ${uiState.connectionMode.label}, Partner mood: ${uiState.raw.presence[partner]?.moods?.joinToString().orEmpty()}"
                                )
                            },
                            label = { Text("✨ Date Idea") }
                        )
                        AssistChip(
                            onClick = {
                                viewModel.requestAiCompanion(
                                    "romantic_letter",
                                    "Write a warm, heartfelt, non-explicit short love letter from ${viewer.displayName} to ${partner.displayName} in English with a sweet Darija closing phrase."
                                )
                            },
                            label = { Text("💌 Love Letter") }
                        )
                        AssistChip(
                            onClick = {
                                viewModel.requestAiCompanion(
                                    "poetry",
                                    "Write a 4-stanza gentle romantic poem celebrating two partners supporting each other across calm and busy days."
                                )
                            },
                            label = { Text("🖋️ Poetry") }
                        )
                        AssistChip(
                            onClick = {
                                viewModel.requestAiCompanion(
                                    "compliment",
                                    "Give 3 genuine, thoughtful compliments ${viewer.displayName} can send ${partner.displayName} right now."
                                )
                            },
                            label = { Text("🌸 Compliments") }
                        )
                        AssistChip(
                            onClick = {
                                viewModel.requestAiCompanion(
                                    "travel_morocco",
                                    "Suggest a cozy 2-day romantic weekend itinerary in Morocco with approximate MAD budget highlights."
                                )
                            },
                            label = { Text("🧭 Morocco Trip") }
                        )
                        AssistChip(
                            onClick = {
                                viewModel.requestAiCompanion(
                                    "journal_prompt",
                                    "Suggest 3 meaningful evening journal & conversation prompts for a couple growing together."
                                )
                            },
                            label = { Text("📓 Journal Prompts") }
                        )
                    }

                    OutlinedTextField(
                        value = customPrompt,
                        onValueChange = { customPrompt = it },
                        label = { Text("Ask for ideas, translation, or gift brainstorm") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )

                    Button(
                        onClick = {
                            if (customPrompt.isNotBlank()) {
                                viewModel.requestAiCompanion("custom_prompt", customPrompt.trim())
                            }
                        },
                        enabled = customPrompt.isNotBlank() && uiState.aiUiState !is AiUiState.Loading,
                        modifier = Modifier.fillMaxWidth().testTag("ai_ask_button")
                    ) {
                        Text("Generate with Gemini AI")
                    }
                }

                when (val s = uiState.aiUiState) {
                    AiUiState.Idle -> Unit
                    AiUiState.Loading -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text("Thinking with Gemini...")
                        }
                    }
                    is AiUiState.Streaming -> {
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                            Text(s.text, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    is AiUiState.Success -> {
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(s.text, style = MaterialTheme.typography.bodyMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = {
                                        viewModel.repo.addSecretLetter(viewer, "AI Note for ${partner.displayName}", s.text, null)
                                        viewModel.showBanner("Saved to Secret Letters!")
                                    }) {
                                        Text("Save as Letter")
                                    }
                                    OutlinedButton(onClick = {
                                        viewModel.repo.sendMessage(viewer, "text", s.text)
                                        viewModel.showBanner("Sent to Chat!")
                                    }) {
                                        Text("Send to Chat")
                                    }
                                }
                            }
                        }
                    }
                    is AiUiState.Error -> {
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.errorContainer) {
                            Text(
                                text = s.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
