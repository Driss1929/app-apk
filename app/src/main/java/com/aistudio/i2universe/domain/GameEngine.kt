package com.aistudio.i2universe.domain

import java.time.Instant

object GameEngine {
    val supportedGames = listOf(
        GameMeta("tic_tac_toe", "Tic-Tac-Toe", "Classic 3x3 duel", "⭕"),
        GameMeta("connect_four", "Connect Four", "Drop discs to link 4", "🔴"),
        GameMeta("rps", "Rock Paper Scissors", "Hidden pick, instant reveal", "✊"),
        GameMeta("two_truths", "Two Truths & a Lie", "Spot the playful bluff", "🎭"),
        GameMeta("hangman", "Word Guess", "Guess the secret word", "🔤"),
        GameMeta("memory_match", "Memory Match", "Flip cozy emoji pairs", "🃏"),
        GameMeta("sudoku", "Mini 4×4 Sudoku", "Solve together cooperatively", "🔢"),
        GameMeta("mind_reading", "Mind Reading", "Guess what your partner answers", "🔮"),
        GameMeta("finish_sentence", "Finish My Sentence", "Complete each other's thought", "✍️"),
        GameMeta("truth_or_dare", "Truth or Dare (PG)", "Sweet, funny & safe prompts", "🎲"),
        GameMeta("would_you_rather", "Would You Rather", "Blind choice & match", "⚖️"),
        GameMeta("couple_bingo", "Couple Bingo", "3×3 shared date & tea card", "🎯"),
        GameMeta("morocco_trivia", "Morocco Trivia", "Cities, food & heritage", "🇲🇦"),
        GameMeta("checkers", "Checkers", "8×8 classic board duel", "♟️"),
        GameMeta("dots_boxes", "Dots & Boxes", "Claim boxes with lines", "🟦"),
        GameMeta("battleship", "Pocket Battleship", "5×5 hidden fleet duel", "🚢"),
        GameMeta("escape_room", "Riad Escape Room", "Solve 3 co-op riddles", "🗝️"),
        GameMeta("never_have_i", "Never Have I Ever", "PG playful story reveal", "🙈"),
        GameMeta("spin_wheel", "Date Spinner", "Spin for instant prompts", "🎡")
    )

    data class GameMeta(
        val type: String,
        val title: String,
        val subtitle: String,
        val emoji: String
    )

    private val memoryEmojis = listOf("🌹", "🫖", "🌙", "🫶", "🌊", "🍓")
    private val mindPrompts = listOf(
        "What snack would your partner pick at midnight?",
        "Which Moroccan city would your partner teleport to right now?",
        "What small gesture instantly brightens your partner's mood?",
        "Tea with mint, iced coffee, or fresh orange juice?"
    )
    private val sentenceStarters = listOf(
        "You always make me laugh when...",
        "Our coziest Sunday morning looks like...",
        "Next time we travel together, I want us to...",
        "One thing I admire quietly about you is..."
    )
    private val pgTruthOrDares = listOf(
        "Truth: What song reminds you of our best afternoon?",
        "Dare: Send a 10-second voice note saying a sweet Darija phrase!",
        "Truth: What small habit of mine secretly makes you smile?",
        "Dare: Draw a tiny heart or sun on the Live Widget right now!"
    )
    private val wouldYouRatherPairs = listOf(
        "Sunset tea in Chefchaouen" to "Stargazing in Merzouga desert",
        "Homemade Moroccan brunch" to "Midnight dessert walk by the ocean",
        "Rainy movie marathon" to "Spontaneous weekend road trip"
    )
    private val moroccoTriviaQuestions = listOf(
        Triple("Which Moroccan city is famous as the Blue Pearl?", "Chefchaouen|Marrakech|Fes|Agadir", "Chefchaouen"),
        Triple("Which dish is traditionally baked inside a conical clay pot?", "Tagine|Harira|Pastilla|Baghrir", "Tagine"),
        Triple("What is the traditional Moroccan mint tea fondly called?", "Atay|Kahwa|Raib|Lben", "Atay"),
        Triple("Which coastal city hosts the Gnaoua World Music Festival?", "Essaouira|Rabat|Ouarzazate|Meknes", "Essaouira")
    )

    fun createSession(id: Long, gameType: String, createdBy: PartnerUsername): MultiplayerGameSession {
        val now = Instant.now().toString()
        val initialMap = when (gameType) {
            "tic_tac_toe" -> (0 until 9).associate { "b$it" to "" }
            "connect_four" -> (0 until 42).associate { "c$it" to "" }
            "rps" -> mapOf("round" to "1", "idrissScore" to "0", "imaneScore" to "0")
            "two_truths" -> mapOf("phase" to "submit", "setter" to createdBy.id)
            "hangman" -> mapOf("phase" to "set_word", "setter" to createdBy.id, "wrongCount" to "0", "guessed" to "")
            "memory_match" -> {
                val deck = (memoryEmojis + memoryEmojis).shuffled()
                buildMap {
                    deck.forEachIndexed { idx, e ->
                        put("card$idx", e)
                        put("matched$idx", "0")
                    }
                    put("idrissPairs", "0")
                    put("imanePairs", "0")
                }
            }
            "sudoku" -> mapOf(
                "s0" to "1", "s1" to "", "s2" to "", "s3" to "4",
                "s4" to "", "s5" to "4", "s6" to "1", "s7" to "",
                "s8" to "", "s9" to "2", "s10" to "3", "s11" to "",
                "s12" to "3", "s13" to "", "s14" to "", "s15" to "2",
                "fixed" to "0,3,5,6,9,10,12,15"
            )
            "mind_reading" -> mapOf("prompt" to mindPrompts.random())
            "finish_sentence" -> mapOf("prompt" to sentenceStarters.random())
            "truth_or_dare" -> mapOf("prompt" to pgTruthOrDares.random())
            "would_you_rather" -> {
                val p = wouldYouRatherPairs.random()
                mapOf("optA" to p.first, "optB" to p.second)
            }
            "couple_bingo" -> mapOf(
                "t0" to "Mint tea together", "t1" to "Shared laugh", "t2" to "Check-in ping",
                "t3" to "Answered daily Q", "t4" to "Sent heart", "t5" to "Walked together",
                "t6" to "Voice note", "t7" to "Planned a date", "t8" to "Morning wake ping"
            )
            "morocco_trivia" -> {
                val t = moroccoTriviaQuestions.random()
                mapOf("q" to t.first, "choices" to t.second, "correct" to t.third)
            }
            "checkers" -> buildMap {
                for (r in 0..7) {
                    for (c in 0..7) {
                        val isDark = (r + c) % 2 == 1
                        val piece = when {
                            isDark && r < 3 -> "m" // Imane (top)
                            isDark && r > 4 -> "i" // Idriss (bottom)
                            else -> ""
                        }
                        put("k${r * 8 + c}", piece)
                    }
                }
            }
            "dots_boxes" -> mapOf("idrissBoxes" to "0", "imaneBoxes" to "0")
            "battleship" -> mapOf("phase" to "place", "idrissHits" to "0", "imaneHits" to "0")
            "escape_room" -> mapOf(
                "stage" to "1",
                "r1" to "I have cities with no houses, mountains with no trees, and water with no fish. What am I?",
                "a1" to "MAP",
                "r2" to "Which sweet Moroccan drink brings us together with fresh green leaves?",
                "a2" to "ATAY",
                "r3" to "I follow you all day, vanish in the dark, and connect two silhouettes in sunlight. What am I?",
                "a3" to "SHADOW"
            )
            "never_have_i" -> mapOf(
                "prompt" to listOf(
                    "Never have I ever stayed up talking until sunrise!",
                    "Never have I ever planned a surprise gift weeks in advance!",
                    "Never have I ever forgotten what I walked into a room for!",
                    "Never have I ever re-read our old messages just to smile!"
                ).random()
            )
            "spin_wheel" -> mapOf(
                "options" to "Mint Tea Walk|Cook Dinner Together|Voice Letter|5-Min Shoulder Massage|Photo Challenge|Movie Pick",
                "spunCount" to "0"
            )
            else -> emptyMap()
        }
        val initialTurn = when (gameType) {
            "two_truths", "hangman" -> createdBy
            else -> createdBy
        }
        return MultiplayerGameSession(
            id = id,
            gameType = gameType,
            status = "active",
            createdBy = createdBy,
            turn = initialTurn,
            winner = null,
            movesCount = 0,
            stateMap = initialMap,
            createdAt = now,
            updatedAt = now
        )
    }

    fun applyMove(
        session: MultiplayerGameSession,
        actor: PartnerUsername,
        payload: Map<String, String>
    ): MultiplayerGameSession {
        if (session.status == "finished") return session
        val map = session.stateMap.toMutableMap()
        val now = Instant.now().toString()
        var nextStatus = session.status
        var nextWinner = session.winner
        var nextTurn = session.turn
        var nextMoves = session.movesCount + 1

        when (session.gameType) {
            "tic_tac_toe" -> {
                if (session.turn != actor) return session
                val cell = payload["cell"]?.toIntOrNull() ?: return session
                if (cell !in 0..8 || map["b$cell"].orEmpty().isNotEmpty()) return session
                val mark = if (actor == PartnerUsername.IDRISS) "X" else "O"
                map["b$cell"] = mark
                val lines = listOf(
                    listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
                    listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
                    listOf(0, 4, 8), listOf(2, 4, 6)
                )
                val won = lines.any { line -> line.all { map["b$it"] == mark } }
                val full = (0..8).all { map["b$it"].orEmpty().isNotEmpty() }
                if (won) {
                    nextStatus = "finished"
                    nextWinner = actor.id
                } else if (full) {
                    nextStatus = "finished"
                    nextWinner = "draw"
                } else {
                    nextTurn = actor.partner()
                }
            }

            "connect_four" -> {
                if (session.turn != actor) return session
                val col = payload["col"]?.toIntOrNull() ?: return session
                if (col !in 0..6) return session
                var targetRow = -1
                for (r in 5 downTo 0) {
                    if (map["c${r * 7 + col}"].orEmpty().isEmpty()) {
                        targetRow = r
                        break
                    }
                }
                if (targetRow == -1) return session
                val mark = if (actor == PartnerUsername.IDRISS) "R" else "Y"
                map["c${targetRow * 7 + col}"] = mark
                if (checkConnectFourWin(map, mark)) {
                    nextStatus = "finished"
                    nextWinner = actor.id
                } else if ((0 until 42).all { map["c$it"].orEmpty().isNotEmpty() }) {
                    nextStatus = "finished"
                    nextWinner = "draw"
                } else {
                    nextTurn = actor.partner()
                }
            }

            "rps" -> {
                val choice = payload["choice"] ?: return session
                if (choice !in listOf("rock", "paper", "scissors")) return session
                map["${actor.id}Choice"] = choice
                val iPick = map["idrissChoice"]
                val mPick = map["imaneChoice"]
                if (!iPick.isNullOrBlank() && !mPick.isNullOrBlank()) {
                    var iScore = map["idrissScore"]?.toIntOrNull() ?: 0
                    var mScore = map["imaneScore"]?.toIntOrNull() ?: 0
                    val roundOutcome = when {
                        iPick == mPick -> "draw"
                        (iPick == "rock" && mPick == "scissors") ||
                            (iPick == "paper" && mPick == "rock") ||
                            (iPick == "scissors" && mPick == "paper") -> {
                            iScore++; "idriss"
                        }
                        else -> {
                            mScore++; "imane"
                        }
                    }
                    map["lastIdrissChoice"] = iPick
                    map["lastImaneChoice"] = mPick
                    map["lastRoundWinner"] = roundOutcome
                    map["idrissScore"] = iScore.toString()
                    map["imaneScore"] = mScore.toString()
                    map.remove("idrissChoice")
                    map.remove("imaneChoice")
                    val round = (map["round"]?.toIntOrNull() ?: 1) + 1
                    map["round"] = round.toString()
                    if (iScore >= 3 || mScore >= 3) {
                        nextStatus = "finished"
                        nextWinner = if (iScore > mScore) "idriss" else "imane"
                    }
                }
            }

            "two_truths" -> {
                val phase = map["phase"] ?: "submit"
                val setter = map["setter"] ?: session.createdBy.id
                if (phase == "submit" && actor.id == setter) {
                    val s0 = payload["stmt0"]?.trim().orEmpty()
                    val s1 = payload["stmt1"]?.trim().orEmpty()
                    val s2 = payload["stmt2"]?.trim().orEmpty()
                    val lie = payload["lieIndex"] ?: "0"
                    if (s0.isBlank() || s1.isBlank() || s2.isBlank()) return session
                    map["stmt0"] = s0
                    map["stmt1"] = s1
                    map["stmt2"] = s2
                    map["lieIndex"] = lie
                    map["phase"] = "guess"
                    nextTurn = actor.partner()
                } else if (phase == "guess" && actor.id != setter) {
                    val guess = payload["guessIndex"] ?: return session
                    map["guessIndex"] = guess
                    map["phase"] = "revealed"
                    nextStatus = "finished"
                    nextWinner = if (guess == map["lieIndex"]) actor.id else setter
                } else return session
            }

            "hangman" -> {
                val phase = map["phase"] ?: "set_word"
                val setter = map["setter"] ?: session.createdBy.id
                if (phase == "set_word" && actor.id == setter) {
                    val word = payload["word"]?.trim()?.uppercase()?.filter { it in 'A'..'Z' }.orEmpty()
                    if (word.length < 3) return session
                    map["secretWord"] = word
                    map["hint"] = payload["hint"]?.trim().orEmpty()
                    map["phase"] = "play"
                    map["guessed"] = ""
                    map["wrongCount"] = "0"
                    nextTurn = actor.partner()
                } else if (phase == "play" && actor.id != setter) {
                    val letter = payload["letter"]?.trim()?.uppercase()?.firstOrNull() ?: return session
                    if (letter !in 'A'..'Z') return session
                    val word = map["secretWord"].orEmpty()
                    val guessed = map["guessed"].orEmpty()
                    if (guessed.contains(letter)) return session
                    val newGuessed = guessed + letter
                    map["guessed"] = newGuessed
                    var wrong = map["wrongCount"]?.toIntOrNull() ?: 0
                    if (!word.contains(letter)) wrong++
                    map["wrongCount"] = wrong.toString()
                    val allRevealed = word.all { newGuessed.contains(it) }
                    if (allRevealed) {
                        map["phase"] = "won"
                        nextStatus = "finished"
                        nextWinner = actor.id
                    } else if (wrong >= 6) {
                        map["phase"] = "lost"
                        nextStatus = "finished"
                        nextWinner = setter
                    }
                } else return session
            }

            "memory_match" -> {
                if (session.turn != actor) return session
                val idx = payload["index"]?.toIntOrNull() ?: return session
                if (idx !in 0 until 12 || map["matched$idx"] == "1") return session
                val first = map["firstPick"]?.toIntOrNull()
                if (first == null) {
                    map["firstPick"] = idx.toString()
                    map.remove("secondPick")
                } else if (first != idx) {
                    map["secondPick"] = idx.toString()
                    if (map["card$first"] == map["card$idx"]) {
                        map["matched$first"] = "1"
                        map["matched$idx"] = "1"
                        val key = "${actor.id}Pairs"
                        map[key] = ((map[key]?.toIntOrNull() ?: 0) + 1).toString()
                        map.remove("firstPick")
                        map.remove("secondPick")
                        val allMatched = (0 until 12).all { map["matched$it"] == "1" }
                        if (allMatched) {
                            val ip = map["idrissPairs"]?.toIntOrNull() ?: 0
                            val mp = map["imanePairs"]?.toIntOrNull() ?: 0
                            nextStatus = "finished"
                            nextWinner = when {
                                ip > mp -> "idriss"
                                mp > ip -> "imane"
                                else -> "draw"
                            }
                        }
                    } else {
                        map.remove("firstPick")
                        map.remove("secondPick")
                        map["lastMismatch"] = "${map["card$first"]} ≠ ${map["card$idx"]}"
                        nextTurn = actor.partner()
                    }
                } else return session
            }

            "sudoku" -> {
                val cell = payload["cell"]?.toIntOrNull() ?: return session
                val digit = payload["digit"] ?: return session
                if (cell !in 0..15) return session
                val fixed = map["fixed"].orEmpty().split(",").mapNotNull { it.toIntOrNull() }.toSet()
                if (cell in fixed) return session
                if (digit !in listOf("", "1", "2", "3", "4")) return session
                map["s$cell"] = digit
                if (isSudokuSolved(map)) {
                    nextStatus = "finished"
                    nextWinner = "both"
                } else {
                    nextTurn = actor.partner()
                }
            }

            "mind_reading", "finish_sentence", "truth_or_dare" -> {
                val text = payload["text"]?.trim().orEmpty()
                if (text.isBlank()) return session
                map["${actor.id}Answer"] = text
                if (!map["idrissAnswer"].isNullOrBlank() && !map["imaneAnswer"].isNullOrBlank()) {
                    nextStatus = "finished"
                    nextWinner = "both"
                } else {
                    nextTurn = actor.partner()
                }
            }

            "would_you_rather" -> {
                val pick = payload["choice"] ?: return session
                map["${actor.id}Pick"] = pick
                val iPick = map["idrissPick"]
                val mPick = map["imanePick"]
                if (!iPick.isNullOrBlank() && !mPick.isNullOrBlank()) {
                    nextStatus = "finished"
                    nextWinner = if (iPick == mPick) "both" else "draw"
                }
            }

            "couple_bingo" -> {
                val tile = payload["tile"]?.toIntOrNull() ?: return session
                if (tile !in 0..8) return session
                val cur = map["marked$tile"].orEmpty()
                map["marked$tile"] = if (cur.isEmpty()) actor.id else ""
                val markedCount = (0..8).count { !map["marked$it"].isNullOrEmpty() }
                if (markedCount >= 9) {
                    nextStatus = "finished"
                    nextWinner = "both"
                }
            }

            "morocco_trivia" -> {
                val pick = payload["choice"] ?: return session
                map["${actor.id}Pick"] = pick
                val iPick = map["idrissPick"]
                val mPick = map["imanePick"]
                if (!iPick.isNullOrBlank() && !mPick.isNullOrBlank()) {
                    val correct = map["correct"].orEmpty()
                    val iOk = iPick == correct
                    val mOk = mPick == correct
                    nextStatus = "finished"
                    nextWinner = when {
                        iOk && mOk -> "both"
                        iOk -> "idriss"
                        mOk -> "imane"
                        else -> "draw"
                    }
                }
            }

            "checkers" -> {
                if (session.turn != actor) return session
                val from = payload["from"]?.toIntOrNull() ?: return session
                val to = payload["to"]?.toIntOrNull() ?: return session
                if (from !in 0..63 || to !in 0..63) return session
                val piece = map["k$from"].orEmpty()
                val myLower = if (actor == PartnerUsername.IDRISS) "i" else "m"
                if (!piece.equals(myLower, ignoreCase = true) || map["k$to"].orEmpty().isNotEmpty()) return session
                val fr = from / 8; val fc = from % 8
                val tr = to / 8; val tc = to % 8
                val dr = tr - fr; val dc = tc - fc
                val isKing = piece == piece.uppercase()
                val forwardOk = isKing || (if (actor == PartnerUsername.IDRISS) dr < 0 else dr > 0)
                if (!forwardOk) return session
                var captured = false
                if (kotlin.math.abs(dr) == 1 && kotlin.math.abs(dc) == 1) {
                    map["k$to"] = if ((actor == PartnerUsername.IDRISS && tr == 0) || (actor == PartnerUsername.IMANE && tr == 7)) piece.uppercase() else piece
                    map["k$from"] = ""
                } else if (kotlin.math.abs(dr) == 2 && kotlin.math.abs(dc) == 2) {
                    val mid = ((fr + tr) / 2) * 8 + (fc + tc) / 2
                    val midPiece = map["k$mid"].orEmpty()
                    val enemyLower = if (actor == PartnerUsername.IDRISS) "m" else "i"
                    if (!midPiece.equals(enemyLower, ignoreCase = true)) return session
                    map["k$mid"] = ""
                    map["k$to"] = if ((actor == PartnerUsername.IDRISS && tr == 0) || (actor == PartnerUsername.IMANE && tr == 7)) piece.uppercase() else piece
                    map["k$from"] = ""
                    captured = true
                } else return session

                val enemyLower = if (actor == PartnerUsername.IDRISS) "m" else "i"
                val enemyLeft = (0..63).any { map["k$it"].orEmpty().equals(enemyLower, ignoreCase = true) }
                if (!enemyLeft) {
                    nextStatus = "finished"
                    nextWinner = actor.id
                } else {
                    if (!captured) nextTurn = actor.partner() else nextTurn = actor.partner()
                }
            }

            "dots_boxes" -> {
                if (session.turn != actor) return session
                val edge = payload["edge"] ?: return session // "h_r_c" (r 0..3, c 0..2) or "v_r_c" (r 0..2, c 0..3)
                if (map.containsKey(edge)) return session
                map[edge] = actor.id
                var claimed = 0
                for (r in 0..2) {
                    for (c in 0..2) {
                        val bKey = "box_${r}_$c"
                        if (!map.containsKey(bKey)) {
                            val top = map.containsKey("h_${r}_$c")
                            val bot = map.containsKey("h_${r + 1}_$c")
                            val left = map.containsKey("v_${r}_$c")
                            val right = map.containsKey("v_${r}_${c + 1}")
                            if (top && bot && left && right) {
                                map[bKey] = actor.id
                                claimed++
                            }
                        }
                    }
                }
                if (claimed > 0) {
                    val scoreKey = "${actor.id}Boxes"
                    map[scoreKey] = ((map[scoreKey]?.toIntOrNull() ?: 0) + claimed).toString()
                } else {
                    nextTurn = actor.partner()
                }
                val totalBoxes = (0..2).sumOf { r -> (0..2).count { c -> map.containsKey("box_${r}_$c") } }
                if (totalBoxes >= 9) {
                    val ib = map["idrissBoxes"]?.toIntOrNull() ?: 0
                    val mb = map["imaneBoxes"]?.toIntOrNull() ?: 0
                    nextStatus = "finished"
                    nextWinner = when {
                        ib > mb -> "idriss"
                        mb > ib -> "imane"
                        else -> "draw"
                    }
                }
            }

            "battleship" -> {
                val phase = map["phase"] ?: "place"
                if (phase == "place") {
                    val ships = payload["ships"]?.split(",")?.mapNotNull { it.toIntOrNull() }?.distinct()?.filter { it in 0..24 } ?: return session
                    if (ships.size != 3) return session
                    map["${actor.id}Ships"] = ships.joinToString(",")
                    if (map.containsKey("idrissShips") && map.containsKey("imaneShips")) {
                        map["phase"] = "battle"
                        nextTurn = PartnerUsername.IDRISS
                    }
                } else if (phase == "battle" && session.turn == actor) {
                    val cell = payload["cell"]?.toIntOrNull() ?: return session
                    if (cell !in 0..24) return session
                    val shotKey = "${actor.id}Shot$cell"
                    if (map.containsKey(shotKey)) return session
                    val enemy = actor.partner()
                    val enemyShips = map["${enemy.id}Ships"].orEmpty().split(",").mapNotNull { it.toIntOrNull() }.toSet()
                    val hit = cell in enemyShips
                    map[shotKey] = if (hit) "hit" else "miss"
                    if (hit) {
                        val hitKey = "${actor.id}Hits"
                        val hits = (map[hitKey]?.toIntOrNull() ?: 0) + 1
                        map[hitKey] = hits.toString()
                        if (hits >= 3) {
                            nextStatus = "finished"
                            nextWinner = actor.id
                        } else nextTurn = enemy
                    } else {
                        nextTurn = enemy
                    }
                } else return session
            }

            "escape_room" -> {
                val stage = map["stage"]?.toIntOrNull() ?: 1
                val guess = payload["guess"]?.trim()?.uppercase().orEmpty()
                val expected = map["a$stage"].orEmpty()
                if (guess.isBlank()) return session
                if (guess == expected || guess.contains(expected)) {
                    map["solved$stage"] = "${actor.displayName}: $guess"
                    if (stage >= 3) {
                        nextStatus = "finished"
                        nextWinner = "both"
                    } else {
                        map["stage"] = (stage + 1).toString()
                    }
                } else {
                    map["lastHint"] = "Not quite '$guess' — hint starts with '${expected.firstOrNull() ?: '?'}' (${expected.length} letters)"
                }
            }

            "never_have_i" -> {
                val pick = payload["choice"] ?: return session
                map["${actor.id}Pick"] = pick
                val iPick = map["idrissPick"]
                val mPick = map["imanePick"]
                if (!iPick.isNullOrBlank() && !mPick.isNullOrBlank()) {
                    nextStatus = "finished"
                    nextWinner = "both"
                }
            }

            "spin_wheel" -> {
                val opts = map["options"].orEmpty().split("|").filter { it.isNotBlank() }
                if (opts.isEmpty()) return session
                val pick = opts.random()
                map["lastSpin"] = pick
                map["lastSpinner"] = actor.displayName
                val count = (map["spunCount"]?.toIntOrNull() ?: 0) + 1
                map["spunCount"] = count.toString()
                nextTurn = actor.partner()
            }
        }

        return session.copy(
            status = nextStatus,
            turn = nextTurn,
            winner = nextWinner,
            movesCount = nextMoves,
            stateMap = map,
            updatedAt = now
        )
    }

    fun redactForViewer(session: MultiplayerGameSession, viewer: PartnerUsername): MultiplayerGameSession {
        if (session.status == "finished") return session
        val map = session.stateMap.toMutableMap()
        when (session.gameType) {
            "rps" -> {
                val partnerKey = "${viewer.partner().id}Choice"
                if (map.containsKey(partnerKey)) {
                    map[partnerKey] = "HIDDEN"
                }
            }
            "two_truths" -> {
                if (map["setter"] != viewer.id && map["phase"] == "guess") {
                    map.remove("lieIndex")
                }
            }
            "hangman" -> {
                if (map["setter"] != viewer.id && map["phase"] == "play") {
                    val word = map["secretWord"].orEmpty()
                    val guessed = map["guessed"].orEmpty()
                    map["maskedWord"] = word.map { ch -> if (guessed.contains(ch)) ch else '_' }.joinToString(" ")
                    map.remove("secretWord")
                }
            }
            "mind_reading", "finish_sentence", "truth_or_dare" -> {
                val partnerKey = "${viewer.partner().id}Answer"
                if (map.containsKey(partnerKey) && !map.containsKey("${viewer.id}Answer")) {
                    map[partnerKey] = "SEALED"
                }
            }
            "would_you_rather", "morocco_trivia", "never_have_i" -> {
                val partnerKey = "${viewer.partner().id}Pick"
                if (map.containsKey(partnerKey) && !map.containsKey("${viewer.id}Pick")) {
                    map[partnerKey] = "SEALED"
                }
            }
            "battleship" -> {
                val partnerKey = "${viewer.partner().id}Ships"
                if (map.containsKey(partnerKey)) {
                    map[partnerKey] = "HIDDEN"
                }
            }
        }
        return session.copy(stateMap = map)
    }

    private fun checkConnectFourWin(map: Map<String, String>, mark: String): Boolean {
        fun cell(r: Int, c: Int): String = if (r in 0..5 && c in 0..6) map["c${r * 7 + c}"].orEmpty() else ""
        val dirs = listOf(0 to 1, 1 to 0, 1 to 1, 1 to -1)
        for (r in 0..5) {
            for (c in 0..6) {
                if (cell(r, c) != mark) continue
                for ((dr, dc) in dirs) {
                    if ((1..3).all { k -> cell(r + dr * k, c + dc * k) == mark }) return true
                }
            }
        }
        return false
    }

    private fun isSudokuSolved(map: Map<String, String>): Boolean {
        val grid = (0 until 16).map { map["s$it"]?.toIntOrNull() ?: return false }
        val target = setOf(1, 2, 3, 4)
        for (r in 0..3) if ((0..3).map { grid[r * 4 + it] }.toSet() != target) return false
        for (c in 0..3) if ((0..3).map { grid[it * 4 + c] }.toSet() != target) return false
        for (br in listOf(0, 2)) for (bc in listOf(0, 2)) {
            val box = listOf(
                grid[br * 4 + bc], grid[br * 4 + bc + 1],
                grid[(br + 1) * 4 + bc], grid[(br + 1) * 4 + bc + 1]
            ).toSet()
            if (box != target) return false
        }
        return true
    }
}
