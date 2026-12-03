package com.aistudio.i2universe.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.i2universe.domain.GameEngine
import com.aistudio.i2universe.domain.MultiplayerGameSession
import com.aistudio.i2universe.domain.PartnerUsername

@Composable
fun GameBoardCard(
    session: MultiplayerGameSession,
    viewer: PartnerUsername,
    onMove: (Map<String, String>) -> Unit
) {
    val meta = GameEngine.supportedGames.firstOrNull { it.type == session.gameType }
    val statusBadge = when {
        session.winner == "draw" -> "🤝 Friendly Draw"
        session.winner == "both" -> "✨ Completed Together"
        session.winner != null -> "🏆 Winner: ${session.winner.replaceFirstChar { it.uppercase() }}"
        session.turn == viewer -> "🎯 Your Turn (${viewer.displayName})"
        else -> "⏳ Waiting for ${session.turn.displayName}"
    }

    WarmElevatedCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("${meta?.emoji ?: "🎮"} ${meta?.title ?: session.gameType}", style = MaterialTheme.typography.titleMedium)
            PillBadge(text = statusBadge)
        }
        Spacer(Modifier.height(10.dp))

        when (session.gameType) {
            "tic_tac_toe" -> TicTacToeBoard(session, viewer, onMove)
            "connect_four" -> ConnectFourBoard(session, viewer, onMove)
            "rps" -> RpsBoard(session, viewer, onMove)
            "two_truths" -> TwoTruthsBoard(session, viewer, onMove)
            "hangman" -> HangmanBoard(session, viewer, onMove)
            "memory_match" -> MemoryMatchBoard(session, viewer, onMove)
            "sudoku" -> MiniSudokuBoard(session, onMove)
            "mind_reading", "finish_sentence", "truth_or_dare" -> PromptAnswerGameBoard(session, viewer, onMove)
            "would_you_rather" -> WouldYouRatherBoard(session, viewer, onMove)
            "couple_bingo" -> CoupleBingoBoard(session, onMove)
            "morocco_trivia" -> MoroccoTriviaBoard(session, viewer, onMove)
            "checkers" -> CheckersBoard(session, viewer, onMove)
            "dots_boxes" -> DotsBoxesBoard(session, viewer, onMove)
            "battleship" -> BattleshipBoard(session, viewer, onMove)
            "escape_room" -> EscapeRoomBoard(session, onMove)
            "never_have_i" -> NeverHaveIEverBoard(session, viewer, onMove)
            "spin_wheel" -> SpinWheelBoard(session, onMove)
        }
    }
}

@Composable
private fun TicTacToeBoard(session: MultiplayerGameSession, viewer: PartnerUsername, onMove: (Map<String, String>) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        for (r in 0..2) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (c in 0..2) {
                    val idx = r * 3 + c
                    val v = session.stateMap["b$idx"].orEmpty()
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .size(64.dp)
                            .clickable(enabled = session.status == "active" && session.turn == viewer && v.isEmpty()) {
                                onMove(mapOf("cell" to idx.toString()))
                            }
                            .testTag("ttt_cell_$idx")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = v.ifEmpty { "·" },
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (v == "X") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectFourBoard(session: MultiplayerGameSession, viewer: PartnerUsername, onMove: (Map<String, String>) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        if (session.status == "active" && session.turn == viewer) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                for (c in 0..6) {
                    FilledTonalButton(
                        onClick = { onMove(mapOf("col" to c.toString())) },
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.weight(1f).height(34.dp)
                    ) { Text("↓") }
                }
            }
        }
        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (r in 0..5) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                        for (c in 0..6) {
                            val mark = session.stateMap["c${r * 7 + c}"].orEmpty()
                            val circleColor = when (mark) {
                                "R" -> Color(0xFFB71C1C)
                                "Y" -> Color(0xFFFBC02D)
                                else -> MaterialTheme.colorScheme.surface
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(CircleShape)
                                    .background(circleColor)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RpsBoard(session: MultiplayerGameSession, viewer: PartnerUsername, onMove: (Map<String, String>) -> Unit) {
    val iScore = session.stateMap["idrissScore"] ?: "0"
    val mScore = session.stateMap["imaneScore"] ?: "0"
    val myChoice = session.stateMap["${viewer.id}Choice"]
    val lastI = session.stateMap["lastIdrissChoice"]
    val lastM = session.stateMap["lastImaneChoice"]
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Score — Idriss $iScore : $mScore Imane (First to 3)", style = MaterialTheme.typography.titleSmall)
        if (!lastI.isNullOrBlank() && !lastM.isNullOrBlank()) {
            Text("Last round: Idriss ($lastI) vs Imane ($lastM)", style = MaterialTheme.typography.bodySmall)
        }
        if (session.status == "active") {
            if (!myChoice.isNullOrBlank()) {
                Text("You locked in $myChoice! Switch to ${viewer.partner().displayName} to pick.", style = MaterialTheme.typography.bodyMedium)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("rock" to "🪨 Rock", "paper" to "📄 Paper", "scissors" to "✂️ Scissors").forEach { (k, lbl) ->
                        Button(onClick = { onMove(mapOf("choice" to k)) }, modifier = Modifier.weight(1f)) {
                            Text(lbl, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TwoTruthsBoard(session: MultiplayerGameSession, viewer: PartnerUsername, onMove: (Map<String, String>) -> Unit) {
    val phase = session.stateMap["phase"] ?: "submit"
    val setter = session.stateMap["setter"]
    var s0 by remember { mutableStateOf("") }
    var s1 by remember { mutableStateOf("") }
    var s2 by remember { mutableStateOf("") }
    var lieIdx by remember { mutableStateOf("0") }

    if (phase == "submit") {
        if (viewer.id == setter) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(s0, { s0 = it }, label = { Text("Statement 1") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(s1, { s1 = it }, label = { Text("Statement 2") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(s2, { s2 = it }, label = { Text("Statement 3") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("0", "1", "2").forEach { idx ->
                        FilterChip(selected = lieIdx == idx, onClick = { lieIdx = idx }, label = { Text("#${idx.toInt() + 1} is Lie") })
                    }
                }
                Button(
                    onClick = { onMove(mapOf("stmt0" to s0, "stmt1" to s1, "stmt2" to s2, "lieIndex" to lieIdx)) },
                    enabled = s0.isNotBlank() && s1.isNotBlank() && s2.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Lock Statements") }
            }
        } else {
            Text("Waiting for partner to write 2 truths & 1 playful bluff.", style = MaterialTheme.typography.bodySmall)
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (i in 0..2) {
                val stmt = session.stateMap["stmt$i"].orEmpty()
                val isRevealed = phase == "revealed"
                val isLie = session.stateMap["lieIndex"] == i.toString()
                OutlinedButton(
                    onClick = { if (phase == "guess" && viewer.id != setter) onMove(mapOf("guessIndex" to i.toString())) },
                    enabled = phase == "guess" && viewer.id != setter,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isRevealed && isLie) "❌ BLUFF: $stmt" else "${i + 1}. $stmt")
                }
            }
        }
    }
}

@Composable
private fun HangmanBoard(session: MultiplayerGameSession, viewer: PartnerUsername, onMove: (Map<String, String>) -> Unit) {
    val phase = session.stateMap["phase"] ?: "set_word"
    val setter = session.stateMap["setter"]
    var word by remember { mutableStateOf("") }
    var hint by remember { mutableStateOf("") }

    if (phase == "set_word") {
        if (viewer.id == setter) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(word, { word = it }, label = { Text("Secret Word (letters A-Z)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(hint, { hint = it }, label = { Text("Sweet Hint (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(onClick = { onMove(mapOf("word" to word, "hint" to hint)) }, enabled = word.trim().length >= 3) {
                    Text("Set Secret Word")
                }
            }
        } else {
            Text("Waiting for partner to choose the secret word.", style = MaterialTheme.typography.bodySmall)
        }
    } else {
        val masked = session.stateMap["maskedWord"] ?: session.stateMap["secretWord"].orEmpty()
        val guessed = session.stateMap["guessed"].orEmpty()
        val wrong = session.stateMap["wrongCount"] ?: "0"
        Text("Word: $masked", style = MaterialTheme.typography.headlineSmall)
        if (!session.stateMap["hint"].isNullOrBlank()) {
            Text("Hint: ${session.stateMap["hint"]}", style = MaterialTheme.typography.bodySmall)
        }
        Text("Mistakes: $wrong / 6", style = MaterialTheme.typography.labelSmall)
        if (session.status == "active" && viewer.id != setter) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 6.dp)) {
                items(('A'..'Z').toList()) { ch ->
                    val used = guessed.contains(ch)
                    FilledTonalButton(
                        onClick = { onMove(mapOf("letter" to ch.toString())) },
                        enabled = !used,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.size(36.dp)
                    ) { Text(ch.toString()) }
                }
            }
        }
    }
}

@Composable
private fun MemoryMatchBoard(session: MultiplayerGameSession, viewer: PartnerUsername, onMove: (Map<String, String>) -> Unit) {
    val firstPick = session.stateMap["firstPick"]?.toIntOrNull()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Pairs — Idriss ${session.stateMap["idrissPairs"] ?: "0"} | Imane ${session.stateMap["imanePairs"] ?: "0"}", style = MaterialTheme.typography.bodySmall)
        for (r in 0..2) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                for (c in 0..3) {
                    val idx = r * 4 + c
                    val matched = session.stateMap["matched$idx"] == "1"
                    val flipped = matched || firstPick == idx
                    Surface(
                        color = if (matched) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clickable(enabled = session.status == "active" && session.turn == viewer && !matched) {
                                onMove(mapOf("index" to idx.toString()))
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(if (flipped) session.stateMap["card$idx"] ?: "✨" else "❓", style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniSudokuBoard(session: MultiplayerGameSession, onMove: (Map<String, String>) -> Unit) {
    val fixed = session.stateMap["fixed"].orEmpty().split(",").mapNotNull { it.toIntOrNull() }.toSet()
    var selectedCell by remember { mutableStateOf<Int?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        for (r in 0..3) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (c in 0..3) {
                    val idx = r * 4 + c
                    val valStr = session.stateMap["s$idx"].orEmpty()
                    val isFixed = idx in fixed
                    Surface(
                        color = when {
                            selectedCell == idx -> MaterialTheme.colorScheme.primaryContainer
                            isFixed -> MaterialTheme.colorScheme.surfaceVariant
                            else -> MaterialTheme.colorScheme.surface
                        },
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(enabled = session.status == "active" && !isFixed) { selectedCell = idx }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(valStr.ifEmpty { "·" }, fontWeight = if (isFixed) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }
        if (session.status == "active" && selectedCell != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("1", "2", "3", "4", "").forEach { d ->
                    FilledTonalButton(onClick = { onMove(mapOf("cell" to selectedCell.toString(), "digit" to d)) }) {
                        Text(if (d.isEmpty()) "Clear" else d)
                    }
                }
            }
        }
    }
}

@Composable
private fun PromptAnswerGameBoard(session: MultiplayerGameSession, viewer: PartnerUsername, onMove: (Map<String, String>) -> Unit) {
    val prompt = session.stateMap["prompt"].orEmpty()
    val myAns = session.stateMap["${viewer.id}Answer"]
    val partnerAns = session.stateMap["${viewer.partner().id}Answer"]
    var input by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(prompt, style = MaterialTheme.typography.titleSmall)
        if (!myAns.isNullOrBlank()) {
            Text("Your answer: $myAns", style = MaterialTheme.typography.bodyMedium)
            if (session.status == "finished") {
                Text("${viewer.partner().displayName}: $partnerAns", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            } else {
                Text("Sealed until ${viewer.partner().displayName} submits too!", style = MaterialTheme.typography.bodySmall)
            }
        } else {
            OutlinedTextField(input, { input = it }, label = { Text("Your answer") }, modifier = Modifier.fillMaxWidth())
            Button(onClick = { onMove(mapOf("text" to input)); input = "" }, enabled = input.isNotBlank()) {
                Text("Lock Answer")
            }
        }
    }
}

@Composable
private fun WouldYouRatherBoard(session: MultiplayerGameSession, viewer: PartnerUsername, onMove: (Map<String, String>) -> Unit) {
    val optA = session.stateMap["optA"].orEmpty()
    val optB = session.stateMap["optB"].orEmpty()
    val myPick = session.stateMap["${viewer.id}Pick"]
    val partnerPick = session.stateMap["${viewer.partner().id}Pick"]

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Would You Rather...", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        listOf(optA, optB).forEach { opt ->
            val picked = myPick == opt
            if (picked) {
                Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) { Text("✓ $opt") }
            } else {
                OutlinedButton(
                    onClick = { onMove(mapOf("choice" to opt)) },
                    enabled = session.status == "active" && myPick == null,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(opt) }
            }
        }
        if (session.status == "finished") {
            Text("${viewer.partner().displayName} picked: $partnerPick", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        } else if (myPick != null) {
            Text("Sealed until ${viewer.partner().displayName} picks too!", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun CoupleBingoBoard(session: MultiplayerGameSession, onMove: (Map<String, String>) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Tap tiles you've completed together!", style = MaterialTheme.typography.bodySmall)
        for (r in 0..2) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                for (c in 0..2) {
                    val idx = r * 3 + c
                    val label = session.stateMap["t$idx"].orEmpty()
                    val markedBy = session.stateMap["marked$idx"].orEmpty()
                    val isMarked = markedBy.isNotEmpty()
                    Surface(
                        color = if (isMarked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(68.dp)
                            .clickable(enabled = session.status == "active") { onMove(mapOf("tile" to idx.toString())) }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                            Text(
                                text = if (isMarked) "✓ $label" else label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isMarked) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoroccoTriviaBoard(session: MultiplayerGameSession, viewer: PartnerUsername, onMove: (Map<String, String>) -> Unit) {
    val q = session.stateMap["q"].orEmpty()
    val choices = session.stateMap["choices"].orEmpty().split("|").filter { it.isNotBlank() }
    val correct = session.stateMap["correct"].orEmpty()
    val myPick = session.stateMap["${viewer.id}Pick"]

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(q, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        choices.forEach { choice ->
            val picked = myPick == choice
            val prefix = when {
                session.status == "finished" && choice == correct -> "✅ "
                picked -> "👉 "
                else -> ""
            }
            OutlinedButton(
                onClick = { onMove(mapOf("choice" to choice)) },
                enabled = session.status == "active" && myPick == null,
                modifier = Modifier.fillMaxWidth()
            ) { Text("$prefix$choice") }
        }
        if (session.status == "finished") {
            Text("Answer: $correct", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        } else if (myPick != null) {
            Text("Choice locked! Waiting for ${viewer.partner().displayName}.", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun CheckersBoard(session: MultiplayerGameSession, viewer: PartnerUsername, onMove: (Map<String, String>) -> Unit) {
    var selectedFrom by remember { mutableStateOf<Int?>(null) }
    val myLower = if (viewer == PartnerUsername.IDRISS) "i" else "m"

    Column(verticalArrangement = Arrangement.spacedBy(3.dp), horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text("Tap your piece, then tap a diagonal square to move or jump.", style = MaterialTheme.typography.bodySmall)
        for (r in 0..7) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                for (c in 0..7) {
                    val idx = r * 8 + c
                    val piece = session.stateMap["k$idx"].orEmpty()
                    val isDark = (r + c) % 2 == 1
                    val isSelected = selectedFrom == idx
                    Surface(
                        color = when {
                            isSelected -> MaterialTheme.colorScheme.tertiaryContainer
                            isDark -> MaterialTheme.colorScheme.surfaceVariant
                            else -> MaterialTheme.colorScheme.surface
                        },
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier
                            .size(34.dp)
                            .clickable(enabled = session.status == "active" && session.turn == viewer && isDark) {
                                if (piece.equals(myLower, ignoreCase = true)) {
                                    selectedFrom = if (selectedFrom == idx) null else idx
                                } else if (selectedFrom != null && piece.isEmpty()) {
                                    onMove(mapOf("from" to selectedFrom.toString(), "to" to idx.toString()))
                                    selectedFrom = null
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            val symbol = when (piece) {
                                "i" -> "🔴"
                                "I" -> "👑"
                                "m" -> "🔵"
                                "M" -> "💠"
                                else -> ""
                            }
                            Text(symbol, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DotsBoxesBoard(session: MultiplayerGameSession, viewer: PartnerUsername, onMove: (Map<String, String>) -> Unit) {
    val ib = session.stateMap["idrissBoxes"] ?: "0"
    val mb = session.stateMap["imaneBoxes"] ?: "0"
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text("Boxes — Idriss $ib : $mb Imane", style = MaterialTheme.typography.titleSmall)
        for (r in 0..3) {
            // Horizontal edges row
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (c in 0..2) {
                    Text("•", fontWeight = FontWeight.Bold)
                    val hKey = "h_${r}_$c"
                    val owner = session.stateMap[hKey]
                    Surface(
                        color = if (owner != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier
                            .width(44.dp)
                            .height(14.dp)
                            .clickable(enabled = session.status == "active" && session.turn == viewer && owner == null) {
                                onMove(mapOf("edge" to hKey))
                            }
                    ) {}
                }
                Text("•", fontWeight = FontWeight.Bold)
            }
            if (r < 3) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (c in 0..3) {
                        val vKey = "v_${r}_$c"
                        val vOwner = session.stateMap[vKey]
                        Surface(
                            color = if (vOwner != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier
                                .width(14.dp)
                                .height(36.dp)
                                .clickable(enabled = session.status == "active" && session.turn == viewer && vOwner == null) {
                                    onMove(mapOf("edge" to vKey))
                                }
                        ) {}
                        if (c < 3) {
                            val boxOwner = session.stateMap["box_${r}_$c"]
                            Box(
                                modifier = Modifier.size(36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    when (boxOwner) {
                                        "idriss" -> "I"
                                        "imane" -> "M"
                                        else -> ""
                                    },
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BattleshipBoard(session: MultiplayerGameSession, viewer: PartnerUsername, onMove: (Map<String, String>) -> Unit) {
    val phase = session.stateMap["phase"] ?: "place"
    val myShipsRaw = session.stateMap["${viewer.id}Ships"]
    var chosenShips by remember(session.id, viewer) { mutableStateOf(emptySet<Int>()) }

    if (phase == "place") {
        if (!myShipsRaw.isNullOrBlank()) {
            Text("⚓ Your 3 ships are anchored safely! Switch to ${viewer.partner().displayName} to place theirs.", style = MaterialTheme.typography.bodySmall)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Pick 3 squares for your secret fleet (${chosenShips.size}/3):", style = MaterialTheme.typography.bodySmall)
                for (r in 0..4) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                        for (c in 0..4) {
                            val idx = r * 5 + c
                            val picked = idx in chosenShips
                            Surface(
                                color = if (picked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clickable {
                                        chosenShips = if (picked) chosenShips - idx else if (chosenShips.size < 3) chosenShips + idx else chosenShips
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) { Text(if (picked) "🚢" else "~") }
                            }
                        }
                    }
                }
                Button(
                    onClick = { onMove(mapOf("ships" to chosenShips.joinToString(","))) },
                    enabled = chosenShips.size == 3,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Lock Secret Fleet") }
            }
        }
    } else {
        val iHits = session.stateMap["idrissHits"] ?: "0"
        val mHits = session.stateMap["imaneHits"] ?: "0"
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Hits — Idriss $iHits/3 · Imane $mHits/3", style = MaterialTheme.typography.titleSmall)
            for (r in 0..4) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    for (c in 0..4) {
                        val idx = r * 5 + c
                        val shot = session.stateMap["${viewer.id}Shot$idx"]
                        Surface(
                            color = when (shot) {
                                "hit" -> MaterialTheme.colorScheme.errorContainer
                                "miss" -> MaterialTheme.colorScheme.surfaceVariant
                                else -> MaterialTheme.colorScheme.secondaryContainer
                            },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clickable(enabled = session.status == "active" && session.turn == viewer && shot == null) {
                                    onMove(mapOf("cell" to idx.toString()))
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(when (shot) { "hit" -> "💥"; "miss" -> "🌊"; else -> "🎯" })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EscapeRoomBoard(session: MultiplayerGameSession, onMove: (Map<String, String>) -> Unit) {
    val stage = session.stateMap["stage"] ?: "1"
    val riddle = session.stateMap["r$stage"].orEmpty()
    val hint = session.stateMap["lastHint"]
    var guess by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Stage $stage of 3 — Cooperative Riad Riddle", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        if (session.status == "finished") {
            Text("🎉 You unlocked all 3 Riad doors together!", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        } else {
            Text(riddle, style = MaterialTheme.typography.bodyMedium)
            if (!hint.isNullOrBlank()) Text("💡 $hint", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(guess, { guess = it }, label = { Text("One-word key") }, singleLine = true, modifier = Modifier.weight(1f))
                Button(onClick = { onMove(mapOf("guess" to guess)); guess = "" }, enabled = guess.isNotBlank()) { Text("Unlock") }
            }
        }
    }
}

@Composable
private fun NeverHaveIEverBoard(session: MultiplayerGameSession, viewer: PartnerUsername, onMove: (Map<String, String>) -> Unit) {
    val prompt = session.stateMap["prompt"].orEmpty()
    val myPick = session.stateMap["${viewer.id}Pick"]
    val partnerPick = session.stateMap["${viewer.partner().id}Pick"]
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(prompt, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onMove(mapOf("choice" to "I have!")) },
                enabled = session.status == "active" && myPick == null,
                modifier = Modifier.weight(1f)
            ) { Text("🙋 I Have") }
            OutlinedButton(
                onClick = { onMove(mapOf("choice" to "Never")) },
                enabled = session.status == "active" && myPick == null,
                modifier = Modifier.weight(1f)
            ) { Text("😇 Never") }
        }
        if (session.status == "finished") {
            Text("${viewer.displayName}: $myPick • ${viewer.partner().displayName}: $partnerPick", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        } else if (myPick != null) {
            Text("Sealed until ${viewer.partner().displayName} answers!", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SpinWheelBoard(session: MultiplayerGameSession, onMove: (Map<String, String>) -> Unit) {
    val lastSpin = session.stateMap["lastSpin"]
    val lastSpinner = session.stateMap["lastSpinner"]
    val count = session.stateMap["spunCount"] ?: "0"
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!lastSpin.isNullOrBlank()) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text("🎡 $lastSpinner spun: $lastSpin", modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Bold)
            }
        } else {
            Text("Spin the shared couple wheel for a spontaneous mini-moment!", style = MaterialTheme.typography.bodySmall)
        }
        Button(onClick = { onMove(mapOf("spin" to "1")) }, modifier = Modifier.fillMaxWidth()) {
            Text("🎡 Spin Couple Wheel ($count spins)")
        }
    }
}


