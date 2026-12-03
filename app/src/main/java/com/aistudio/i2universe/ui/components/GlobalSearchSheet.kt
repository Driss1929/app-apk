package com.aistudio.i2universe.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.aistudio.i2universe.domain.DarijaSearch
import com.aistudio.i2universe.ui.viewmodel.UniverseUiState

private data class GlobalSearchHit(val category: String, val title: String, val snippet: String)

@Composable
fun GlobalSearchDialog(
    uiState: UniverseUiState,
    onDismiss: () -> Unit,
    onOpenChapter: (Int) -> Unit
) {
    var query by remember { mutableStateOf("") }

    val hits by remember(query, uiState) {
        derivedStateOf {
            if (query.trim().length < 2) emptyList()
            else buildList {
                uiState.raw.messages.filter { !it.deletedForEveryone && DarijaSearch.matches(it.body, query) }
                    .take(10)
                    .forEach { add(GlobalSearchHit("Chat · ${it.senderUsername.displayName}", it.body.take(80), it.createdAt.take(10))) }
                uiState.visibleJournals.filter { DarijaSearch.matches("${it.title} ${it.body}", query) }
                    .take(8)
                    .forEach { add(GlobalSearchHit("Journal", it.title, it.body.take(80))) }
                uiState.raw.memories.filter { DarijaSearch.matches("${it.title} ${it.caption} ${it.locationLabel}", query) }
                    .take(8)
                    .forEach { add(GlobalSearchHit("Memory", it.title, "${it.dateKey} · ${it.caption.take(60)}")) }
                uiState.raw.encyclopedia.filter { DarijaSearch.matches("${it.key} ${it.value}", query) }
                    .take(8)
                    .forEach { add(GlobalSearchHit("Handbook", "${it.ownerUsername.displayName}: ${it.key}", it.value)) }
                uiState.questionsByChapter.values.flatten()
                    .filter { DarijaSearch.matches("${it.promptEn} ${it.promptFr} ${it.promptDarija}", query) }
                    .take(8)
                    .forEach { add(GlobalSearchHit("Quiz Ch.${it.chapterNumber}", it.promptEn, it.promptDarija)) }
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 360.dp, max = 620.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Global Search (EN / FR / Darija / AR)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close") }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = { Text("Try 3afak, bzaf, marrakech, coffee...") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                if (query.trim().length < 2) {
                    Text("Type at least 2 characters — Arabizi (3/7/9) and Arabic script are normalized automatically.", style = MaterialTheme.typography.bodySmall)
                } else if (hits.isEmpty()) {
                    Text("No matching items found.", style = MaterialTheme.typography.bodySmall)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(hits) { hit ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                onClick = {
                                    if (hit.category.startsWith("Quiz Ch.")) {
                                        val ch = hit.category.removePrefix("Quiz Ch.").toIntOrNull()
                                        if (ch != null) {
                                            onDismiss()
                                            onOpenChapter(ch)
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(hit.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(hit.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    if (hit.snippet.isNotBlank()) {
                                        Text(hit.snippet, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
