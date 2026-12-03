package com.aistudio.i2universe.data

import com.aistudio.i2universe.domain.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min

class UniverseRepository(
    private val dao: UniverseDao,
    val content: AssetContentLoader
) {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    private val _state = MutableStateFlow(UniverseState())
    val state: StateFlow<UniverseState> = _state.asStateFlow()

    init {
        scope.launch {
            val snap = dao.getSnapshot()
            if (snap != null) {
                runCatching { json.decodeFromString<UniverseState>(snap.stateJson) }
                    .getOrNull()
                    ?.let { loaded -> _state.value = loaded }
            } else {
                persistSnapshot(_state.value)
            }
        }
    }

    private suspend fun persistSnapshot(s: UniverseState) {
        dao.upsertSnapshot(
            UniverseSnapshotEntity(
                id = 1,
                stateJson = json.encodeToString(s),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun update(
        auditActor: PartnerUsername? = null,
        auditCategory: String? = null,
        auditSummary: String? = null,
        transform: (UniverseState) -> UniverseState
    ) {
        val updated = mutex.withLock {
            val next = transform(_state.value)
            _state.value = next
            persistSnapshot(next)
            next
        }
        if (auditActor != null && auditCategory != null && auditSummary != null) {
            dao.insertAudit(
                ActivityAuditEntity(
                    actor = auditActor.id,
                    category = auditCategory,
                    summary = auditSummary,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
        updated
    }

    fun switchPartner(target: PartnerUsername) {
        scope.launch {
            update { it.copy(activeViewer = target) }
        }
    }

    fun setLanguage(user: PartnerUsername, lang: LanguageCode) {
        scope.launch {
            update { s ->
                s.copy(
                    workspace = s.workspace.copy(
                        perUserLanguage = s.workspace.perUserLanguage + (user to lang)
                    )
                )
            }
        }
    }

    fun setThemePreset(user: PartnerUsername, preset: ThemePreset) {
        scope.launch {
            update { s ->
                s.copy(
                    workspace = s.workspace.copy(
                        perUserThemePreset = s.workspace.perUserThemePreset + (user to preset)
                    )
                )
            }
        }
    }

    fun toggleDarkTheme(user: PartnerUsername) {
        scope.launch {
            update { s ->
                val cur = s.workspace.perUserDarkTheme[user] ?: false
                s.copy(
                    workspace = s.workspace.copy(
                        perUserDarkTheme = s.workspace.perUserDarkTheme + (user to !cur)
                    )
                )
            }
        }
    }

    fun setExperienceMode(user: PartnerUsername, mode: ExperienceMode) {
        scope.launch {
            update { s ->
                s.copy(
                    workspace = s.workspace.copy(
                        perUserMode = s.workspace.perUserMode + (user to mode)
                    )
                )
            }
        }
    }

    fun setConnectionMode(user: PartnerUsername, mode: ConnectionMode) {
        scope.launch {
            update { s ->
                s.copy(
                    workspace = s.workspace.copy(
                        perUserConnectionMode = s.workspace.perUserConnectionMode + (user to mode)
                    )
                )
            }
        }
    }

    fun setReducedMotion(enabled: Boolean) {
        scope.launch {
            update { s -> s.copy(workspace = s.workspace.copy(reducedMotion = enabled)) }
        }
    }

    fun updateWorkspaceDates(
        nickname: String,
        relationshipStart: String?,
        firstMeeting: String?,
        nextMeeting: String?,
        anniversary: String?,
        timezone: Pair<PartnerUsername, String>? = null,
        couplePhotoUri: String? = null
    ) {
        scope.launch {
            update { s ->
                val tzMap = if (timezone != null) {
                    s.workspace.perUserTimezone + timezone
                } else s.workspace.perUserTimezone
                s.copy(
                    workspace = s.workspace.copy(
                        coupleNickname = nickname.ifBlank { s.workspace.coupleNickname },
                        relationshipStartDate = relationshipStart,
                        firstMeetingDate = firstMeeting,
                        nextMeetingDate = nextMeeting,
                        anniversaryDate = anniversary,
                        perUserTimezone = tzMap,
                        couplePhotoUri = couplePhotoUri ?: s.workspace.couplePhotoUri
                    )
                )
            }
        }
    }

    fun addCountdown(actor: PartnerUsername, title: String, targetIso: String, emoji: String) {
        if (title.isBlank() || targetIso.isBlank()) return
        scope.launch {
            update { s ->
                val id = s.nextId
                val item = CountdownItem(id, title.trim(), targetIso.trim(), "custom", emoji.ifBlank { "✨" }, actor)
                s.copy(
                    workspace = s.workspace.copy(countdowns = s.workspace.countdowns + item),
                    nextId = id + 1
                )
            }
        }
    }

    fun updateConsent(user: PartnerUsername, newConsent: ConsentSettings, detail: String) {
        scope.launch {
            update(user, "consent", detail) { s ->
                val logId = s.nextId
                val entry = SensitiveAccessLogEntry(
                    id = logId,
                    actorUsername = user,
                    targetUsername = user.partner(),
                    category = "consent",
                    action = "consent_updated",
                    detail = detail,
                    createdAt = Instant.now().toString()
                )
                s.copy(
                    consents = s.consents + (user to newConsent.copy(updatedAt = Instant.now().toString())),
                    accessLogs = (listOf(entry) + s.accessLogs).take(120),
                    nextId = logId + 1
                )
            }
        }
    }

    fun updatePresence(user: PartnerUsername, nextState: PartnerPresenceState) {
        scope.launch {
            update { s ->
                s.copy(presence = s.presence + (user to nextState.copy(updatedAt = Instant.now().toString())))
            }
        }
    }

    fun sendAffection(sender: PartnerUsername, gestureId: String, label: String, emoji: String) {
        scope.launch {
            update { s ->
                val today = LocalDate.now().toString()
                val currentCap = s.workspace.affectionXpToday[sender]
                val usedToday = if (currentCap?.first == today) currentCap.second else 0
                val xpEarned = min(5, max(0, 30 - usedToday))
                val coinsEarned = if (xpEarned > 0) 2 else 0
                val id = s.nextId
                val event = AffectionEvent(id, sender, sender.partner(), gestureId, label, emoji, Instant.now().toString())
                val chatMsg = ChatMessage(
                    id = id + 1,
                    senderUsername = sender,
                    kind = "affection",
                    body = "$emoji Sent $label",
                    createdAt = Instant.now().toString()
                )
                s.copy(
                    affectionEvents = (listOf(event) + s.affectionEvents).take(40),
                    messages = s.messages + chatMsg,
                    workspace = s.workspace.copy(
                        xp = s.workspace.xp + xpEarned,
                        coins = s.workspace.coins + coinsEarned,
                        affectionXpToday = s.workspace.affectionXpToday + (sender to (today to (usedToday + xpEarned)))
                    ),
                    nextId = id + 2
                )
            }
        }
    }

    fun saveLocationFix(user: PartnerUsername, lat: Double, lng: Double, accuracyMeters: Double, cityLabel: String?) {
        scope.launch {
            update(user, "gps", "GPS update saved") { s ->
                val rec = StoredLocationRecord(user, lat, lng, accuracyMeters, cityLabel, Instant.now().toString())
                val id = s.nextId
                val log = SensitiveAccessLogEntry(
                    id = id,
                    actorUsername = user,
                    targetUsername = user,
                    category = "location",
                    action = "gps_updated",
                    detail = cityLabel ?: "Coordinates updated",
                    createdAt = Instant.now().toString()
                )
                s.copy(
                    locations = s.locations + (user to rec),
                    accessLogs = (listOf(log) + s.accessLogs).take(120),
                    nextId = id + 1
                )
            }
        }
    }

    fun postSafeCheckIn(user: PartnerUsername, status: String, label: String, note: String) {
        scope.launch {
            update { s ->
                val id = s.nextId
                val item = SafeCheckIn(id, user, status, label, note.trim(), Instant.now().toString())
                s.copy(
                    checkIns = (listOf(item) + s.checkIns).take(40),
                    nextId = id + 1
                )
            }
        }
    }

    // ==================== LIVE WIDGET STUDIO ====================

    fun updateWidget(
        sender: PartnerUsername,
        title: String,
        widgetType: String,
        backgroundId: String,
        textContent: String,
        stickers: List<String>,
        strokes: List<StrokePoint>,
        secretHiddenText: String
    ) {
        scope.launch {
            update { s ->
                val current = s.widgets[sender] ?: PartnerWidget(
                    id = "widget_${sender.id}",
                    senderUsername = sender,
                    recipientUsername = sender.partner(),
                    title = title
                )
                val now = Instant.now().toString()
                val revNum = current.revision + 1
                val revEntry = WidgetRevision(
                    revision = current.revision,
                    title = current.title,
                    widgetType = current.widgetType,
                    backgroundId = current.backgroundId,
                    textContent = current.textContent,
                    stickers = current.stickers,
                    strokes = current.strokes,
                    updatedBy = sender,
                    updatedAt = current.updatedAt.ifBlank { now }
                )
                val updatedWidget = current.copy(
                    title = title.ifBlank { "Thinking of you" },
                    widgetType = widgetType,
                    backgroundId = backgroundId,
                    textContent = textContent,
                    stickers = stickers,
                    strokes = strokes,
                    secretHiddenText = secretHiddenText,
                    revision = revNum,
                    revisions = (listOf(revEntry) + current.revisions).take(8),
                    updatedAt = now
                )
                s.copy(
                    widgets = s.widgets + (sender to updatedWidget),
                    workspace = s.workspace.copy(xp = s.workspace.xp + 4)
                )
            }
        }
    }

    fun interactWithPartnerWidget(
        actor: PartnerUsername,
        senderKey: PartnerUsername,
        action: String,
        payload: String = ""
    ) {
        scope.launch {
            update { s ->
                val w = s.widgets[senderKey] ?: return@update s
                val now = Instant.now().toString()
                val nextId = s.nextId
                val nextW = when (action) {
                    "water_plant" -> w.copy(plantGrowth = min(100, w.plantGrowth + 10), updatedAt = now)
                    "heart_jar" -> w.copy(heartJarCount = w.heartJarCount + 1, updatedAt = now)
                    "toggle_mute" -> w.copy(mutedByRecipient = !w.mutedByRecipient)
                    "react" -> w.copy(reactions = (w.reactions + WidgetReaction(actor, payload, now)).takeLast(20))
                    "reply" -> if (payload.isNotBlank()) {
                        w.copy(replies = (w.replies + WidgetReply(nextId, actor, payload.trim(), now)).takeLast(20))
                    } else w
                    "restore_rev" -> {
                        val revNum = payload.toIntOrNull()
                        val rev = w.revisions.firstOrNull { it.revision == revNum }
                        if (rev != null) {
                            w.copy(
                                title = rev.title,
                                widgetType = rev.widgetType,
                                backgroundId = rev.backgroundId,
                                textContent = rev.textContent,
                                stickers = rev.stickers,
                                strokes = rev.strokes,
                                updatedAt = now
                            )
                        } else w
                    }
                    else -> w
                }
                s.copy(widgets = s.widgets + (senderKey to nextW), nextId = nextId + 1)
            }
        }
    }

    // ==================== CHAT HUB ====================

    fun sendMessage(
        sender: PartnerUsername,
        kind: String,
        body: String,
        mediaUri: String? = null,
        durationSec: Int? = null,
        poll: ChatPoll? = null,
        replyToId: Long? = null
    ) {
        scope.launch {
            update { s ->
                val id = s.nextId
                val msg = ChatMessage(
                    id = id,
                    clientMessageId = "msg_$id",
                    senderUsername = sender,
                    kind = kind,
                    body = body,
                    mediaUri = mediaUri,
                    durationSec = durationSec,
                    poll = poll,
                    replyToId = replyToId,
                    createdAt = Instant.now().toString()
                )
                s.copy(
                    messages = s.messages + msg,
                    workspace = s.workspace.copy(xp = s.workspace.xp + 2, coins = s.workspace.coins + 1),
                    nextId = id + 1
                )
            }
        }
    }

    fun reactToMessage(actor: PartnerUsername, messageId: Long, emoji: String) {
        scope.launch {
            update { s ->
                val updated = s.messages.map { m ->
                    if (m.id != messageId) m else {
                        val exists = m.reactions.any { it.username == actor && it.emoji == emoji }
                        val next = if (exists) {
                            m.reactions.filterNot { it.username == actor && it.emoji == emoji }
                        } else {
                            m.reactions + MessageReaction(actor, emoji)
                        }
                        m.copy(reactions = next)
                    }
                }
                s.copy(messages = updated)
            }
        }
    }

    fun votePoll(actor: PartnerUsername, messageId: Long, optionId: String) {
        scope.launch {
            update { s ->
                val updated = s.messages.map { m ->
                    val poll = m.poll ?: return@map m
                    if (m.id != messageId) return@map m
                    val nextOpts = poll.options.map { opt ->
                        val cleaned = opt.votes.filterNot { it == actor }
                        if (opt.id == optionId) opt.copy(votes = cleaned + actor) else opt.copy(votes = cleaned)
                    }
                    m.copy(poll = poll.copy(options = nextOpts))
                }
                s.copy(messages = updated)
            }
        }
    }

    fun toggleMessageFlag(actor: PartnerUsername, messageId: Long, flag: String) {
        scope.launch {
            update { s ->
                val updated = s.messages.map { m ->
                    if (m.id != messageId) m else when (flag) {
                        "pin" -> m.copy(pinned = !m.pinned)
                        "bookmark" -> {
                            val next = if (actor in m.bookmarkedBy) m.bookmarkedBy - actor else m.bookmarkedBy + actor
                            m.copy(bookmarkedBy = next)
                        }
                        "delete_for_me" -> m.copy(deletedForUsers = (m.deletedForUsers + actor).distinct())
                        "delete_everyone" -> m.copy(deletedForEveryone = true, body = "Message unsent")
                        else -> m
                    }
                }
                s.copy(messages = updated)
            }
        }
    }

    fun markPartnerMessagesRead(viewer: PartnerUsername) {
        scope.launch {
            update { s ->
                val consent = s.consents[viewer] ?: ConsentSettings()
                if (!consent.readReceipts) return@update s
                val now = Instant.now().toString()
                var changed = false
                val next = s.messages.map { m ->
                    if (m.senderUsername != viewer && m.readByRecipientAt == null) {
                        changed = true
                        m.copy(readByRecipientAt = now)
                    } else m
                }
                if (!changed) s else s.copy(messages = next)
            }
        }
    }

    fun addSharedLink(actor: PartnerUsername, title: String, url: String, category: String) {
        if (title.isBlank() || url.isBlank()) return
        scope.launch {
            update { s ->
                val id = s.nextId
                val item = SharedLinkItem(id, actor, title.trim(), url.trim(), category, Instant.now().toString())
                s.copy(
                    connection = s.connection.copy(sharedLinks = listOf(item) + s.connection.sharedLinks),
                    nextId = id + 1
                )
            }
        }
    }

    // ==================== 50-CHAPTER QUIZ & DISCOVERY ====================

    fun saveQuizAnswer(
        user: PartnerUsername,
        question: QuestionSeed,
        answer: AnswerPayload,
        prediction: AnswerPayload? = null,
        isSkipped: Boolean = false
    ) {
        scope.launch {
            update { s ->
                val filteredAnswers = s.quizAnswers.filterNot {
                    it.questionId == question.stableId && it.username == user
                } + StoredAnswer(question.stableId, question.chapterNumber, user, answer, isSkipped)

                val filteredPreds = if (prediction != null) {
                    s.quizPredictions.filterNot {
                        it.questionId == question.stableId && it.predictorUsername == user
                    } + StoredPrediction(question.stableId, question.chapterNumber, user, prediction)
                } else s.quizPredictions

                val chapterQuestions = content.questionsByChapter[question.chapterNumber].orEmpty()
                val reqIds = chapterQuestions.filter { it.isRequired }.map { it.stableId }.toSet()
                val iCount = filteredAnswers.count { it.chapterNumber == question.chapterNumber && it.username == PartnerUsername.IDRISS && it.questionId in reqIds }
                val mCount = filteredAnswers.count { it.chapterNumber == question.chapterNumber && it.username == PartnerUsername.IMANE && it.questionId in reqIds }
                val prevProg = s.chapterProgress[question.chapterNumber] ?: ChapterProgress(
                    chapterNumber = question.chapterNumber,
                    isUnlocked = question.chapterNumber == 1
                )
                val (nextProg, unlockNext) = JourneyLogic.evaluateChapterTransition(
                    question.chapterNumber,
                    reqIds.size,
                    iCount,
                    mCount,
                    prevProg
                )
                val nextProgressMap = s.chapterProgress.toMutableMap()
                nextProgressMap[question.chapterNumber] = nextProg
                if (unlockNext) {
                    val nxt = question.chapterNumber + 1
                    val existing = nextProgressMap[nxt] ?: ChapterProgress(chapterNumber = nxt)
                    nextProgressMap[nxt] = existing.copy(isUnlocked = true)
                }
                s.copy(
                    quizAnswers = filteredAnswers,
                    quizPredictions = filteredPreds,
                    chapterProgress = nextProgressMap,
                    workspace = s.workspace.copy(xp = s.workspace.xp + 6, coins = s.workspace.coins + 3)
                )
            }
        }
    }

    fun submitDailyAnswer(user: PartnerUsername, dateKey: String, text: String) {
        if (text.isBlank()) return
        scope.launch {
            update { s ->
                val cur = s.dailyAnswers[dateKey].orEmpty()
                val updated = cur + (user to text.trim())
                s.copy(
                    dailyAnswers = s.dailyAnswers + (dateKey to updated),
                    workspace = s.workspace.copy(xp = s.workspace.xp + 10, coins = s.workspace.coins + 5)
                )
            }
        }
    }

    fun toggleChallengeCompletion(user: PartnerUsername, key: String) {
        scope.launch {
            update { s ->
                val cur = s.completedChallenges[key].orEmpty()
                val next = if (user in cur) cur - user else cur + user
                val gainXp = if (user !in cur) 12 else 0
                val gainCoins = if (user !in cur) 8 else 0
                s.copy(
                    completedChallenges = s.completedChallenges + (key to next),
                    workspace = s.workspace.copy(
                        xp = s.workspace.xp + gainXp,
                        coins = s.workspace.coins + gainCoins
                    )
                )
            }
        }
    }

    // ==================== GAMES, COURT, PET, HOME, SWIPE ====================

    fun startNewGame(actor: PartnerUsername, gameType: String) {
        scope.launch {
            update { s ->
                val id = s.nextId
                val session = GameEngine.createSession(id, gameType, actor)
                s.copy(games = listOf(session) + s.games, nextId = id + 1)
            }
        }
    }

    fun makeGameMove(actor: PartnerUsername, gameId: Long, payload: Map<String, String>) {
        scope.launch {
            update { s ->
                val updatedGames = s.games.map { g ->
                    if (g.id != gameId) g else GameEngine.applyMove(g, actor, payload)
                }
                s.copy(
                    games = updatedGames,
                    workspace = s.workspace.copy(xp = s.workspace.xp + 4, coins = s.workspace.coins + 2)
                )
            }
        }
    }

    fun fileCourtCase(actor: PartnerUsername, title: String, charge: String) {
        if (title.isBlank() || charge.isBlank()) return
        scope.launch {
            update { s ->
                val id = s.nextId
                val c = CourtCase(id, actor, actor.partner(), title.trim(), charge.trim(), createdAt = Instant.now().toString())
                s.copy(courtCases = listOf(c) + s.courtCases, nextId = id + 1)
            }
        }
    }

    fun respondCourtCase(actor: PartnerUsername, caseId: Long, evidence: String?, vote: String?) {
        scope.launch {
            update { s ->
                val next = s.courtCases.map { c ->
                    if (c.id != caseId) c else {
                        var updated = c
                        if (!evidence.isNullOrBlank()) {
                            updated = if (actor == PartnerUsername.IDRISS) {
                                updated.copy(evidenceIdriss = evidence.trim())
                            } else {
                                updated.copy(evidenceImane = evidence.trim())
                            }
                        }
                        if (!vote.isNullOrBlank()) {
                            val newVotes = updated.votes + (actor to vote)
                            val verdict = if (newVotes.size == 2) {
                                if (newVotes[PartnerUsername.IDRISS] == newVotes[PartnerUsername.IMANE]) vote
                                else "compromise_tea_date"
                            } else updated.verdict
                            updated = updated.copy(votes = newVotes, verdict = verdict)
                        }
                        updated
                    }
                }
                s.copy(courtCases = next)
            }
        }
    }

    fun interactPet(actor: PartnerUsername, action: String, newName: String? = null, species: String? = null, accessory: String? = null) {
        scope.launch {
            update { s ->
                val p = s.pet
                val now = Instant.now().toString().substring(11, 16)
                val entryId = s.nextId
                val updatedPet = when (action) {
                    "adopt" -> p.copy(
                        adopted = true,
                        name = newName?.ifBlank { "Mochi" } ?: p.name,
                        species = species ?: p.species,
                        lastInteractionBy = actor,
                        lastActionLabel = "Adopted together",
                        diary = listOf(PetDiaryEntry(entryId, actor, "Adopted ${newName ?: p.name}", now)) + p.diary
                    )
                    "feed" -> p.copy(
                        fullness = min(100, max(35, p.fullness + 18)),
                        happiness = min(100, max(35, p.happiness + 8)),
                        xp = p.xp + 12,
                        level = 1 + (p.xp + 12) / 50,
                        lastInteractionBy = actor,
                        lastActionLabel = "Fed warm treat",
                        diary = (listOf(PetDiaryEntry(entryId, actor, "Shared a cozy snack", now)) + p.diary).take(20)
                    )
                    "play" -> p.copy(
                        happiness = min(100, max(35, p.happiness + 20)),
                        energy = max(35, p.energy - 8),
                        xp = p.xp + 15,
                        level = 1 + (p.xp + 15) / 50,
                        lastInteractionBy = actor,
                        lastActionLabel = "Played together",
                        diary = (listOf(PetDiaryEntry(entryId, actor, "Playtime burst", now)) + p.diary).take(20)
                    )
                    "rest" -> p.copy(
                        energy = min(100, max(35, p.energy + 25)),
                        xp = p.xp + 8,
                        level = 1 + (p.xp + 8) / 50,
                        lastInteractionBy = actor,
                        lastActionLabel = "Cozy nap",
                        diary = (listOf(PetDiaryEntry(entryId, actor, "Tucked in for rest", now)) + p.diary).take(20)
                    )
                    "accessory" -> p.copy(
                        accessory = accessory ?: p.accessory,
                        lastInteractionBy = actor,
                        lastActionLabel = "Styled accessory"
                    )
                    else -> p
                }
                s.copy(
                    pet = updatedPet,
                    workspace = s.workspace.copy(xp = s.workspace.xp + 5, coins = s.workspace.coins + 2),
                    nextId = entryId + 1
                )
            }
        }
    }

    fun updateVirtualHome(
        actor: PartnerUsername,
        room: String? = null,
        lightingMood: String? = null,
        addItem: PlacedHomeItem? = null,
        waterPlantId: Long? = null,
        addPlantName: String? = null,
        dreamProposal: DreamHomeProposal? = null
    ) {
        scope.launch {
            update { s ->
                val h = s.virtualHome
                val nextId = s.nextId
                val nextPlants = h.gardenPlants.map { pl ->
                    if (waterPlantId == pl.id) pl.copy(growthPct = min(100, pl.growthPct + 15), wateredBy = actor, wateredAt = "Just now")
                    else pl
                }.let { list ->
                    if (!addPlantName.isNullOrBlank()) {
                        list + GardenPlant(nextId, addPlantName.trim(), "mint_herb", 20, actor, "Planted today")
                    } else list
                }
                val nextItems = if (addItem != null) h.placedItems + addItem else h.placedItems
                val nextProposals = if (dreamProposal != null) h.dreamHomeProposals + (actor to dreamProposal) else h.dreamHomeProposals
                s.copy(
                    virtualHome = h.copy(
                        activeRoom = room ?: h.activeRoom,
                        lightingMood = lightingMood ?: h.lightingMood,
                        placedItems = nextItems,
                        gardenPlants = nextPlants,
                        dreamHomeProposals = nextProposals
                    ),
                    nextId = nextId + 1
                )
            }
        }
    }

    fun swipeVote(actor: PartnerUsername, deckKey: String, cardId: String, choice: String) {
        scope.launch {
            update { s ->
                val deckMap = s.swipeVotes[deckKey].orEmpty()
                val userVotes = deckMap[actor].orEmpty() + (cardId to choice)
                s.copy(swipeVotes = s.swipeVotes + (deckKey to (deckMap + (actor to userVotes))))
            }
        }
    }

    // ==================== OUR LIFE, VAULT & MEMORY ====================

    fun addJournal(actor: PartnerUsername, title: String, body: String, visibility: String, unlockDate: String?, moodTag: String) {
        if (title.isBlank() || body.isBlank()) return
        scope.launch {
            update { s ->
                val id = s.nextId
                val entry = JournalEntry(id, actor, visibility, visibility, unlockDate?.takeIf { it.isNotBlank() }, title.trim(), body.trim(), moodTag, createdAt = Instant.now().toString())
                s.copy(journals = listOf(entry) + s.journals, nextId = id + 1)
            }
        }
    }

    fun addSecretLetter(actor: PartnerUsername, title: String, body: String, unlockDate: String?) {
        if (title.isBlank() || body.isBlank()) return
        scope.launch {
            update { s ->
                val id = s.nextId
                val l = SecretLetter(id, actor, title.trim(), body.trim(), unlockDate?.takeIf { it.isNotBlank() }, false, Instant.now().toString())
                s.copy(letters = listOf(l) + s.letters, nextId = id + 1)
            }
        }
    }

    fun addMemory(actor: PartnerUsername, title: String, caption: String, dateKey: String, location: String, imageUri: String?) {
        if (title.isBlank()) return
        scope.launch {
            update { s ->
                val id = s.nextId
                val m = MemoryItem(id, actor, title.trim(), caption.trim(), dateKey.ifBlank { LocalDate.now().toString() }, location.trim(), imageUri, createdAt = Instant.now().toString())
                s.copy(memories = listOf(m) + s.memories, workspace = s.workspace.copy(xp = s.workspace.xp + 8), nextId = id + 1)
            }
        }
    }

    fun setVaultPin(user: PartnerUsername, pin: String) {
        scope.launch {
            update(user, "vault", "Vault PIN configured") { s ->
                s.copy(
                    workspace = s.workspace.copy(
                        perUserVaultPin = s.workspace.perUserVaultPin + (user to pin)
                    )
                )
            }
        }
    }

    fun addVaultDoc(owner: PartnerUsername, visibility: String, docType: String, title: String, ref: String, expiry: String, notes: String) {
        if (title.isBlank()) return
        scope.launch {
            update(owner, "vault", "Added vault item: $docType") { s ->
                val id = s.nextId
                val d = VaultDocument(id, owner, visibility, docType, title.trim(), ref.trim(), expiry.trim(), notes.trim(), Instant.now().toString())
                s.copy(vaultDocuments = listOf(d) + s.vaultDocuments, nextId = id + 1)
            }
        }
    }

    fun addAppreciation(actor: PartnerUsername, text: String) {
        if (text.isBlank()) return
        scope.launch {
            update { s ->
                val id = s.nextId
                s.copy(appreciationJar = listOf(AppreciationNote(id, actor, text.trim(), Instant.now().toString())) + s.appreciationJar, nextId = id + 1)
            }
        }
    }

    fun addLoveCoupon(actor: PartnerUsername, title: String, desc: String, emoji: String) {
        if (title.isBlank()) return
        scope.launch {
            update { s ->
                val id = s.nextId
                s.copy(loveCoupons = listOf(LoveCoupon(id, actor, title.trim(), desc.trim(), emoji.ifBlank { "🎟️" }, createdAt = Instant.now().toString())) + s.loveCoupons, nextId = id + 1)
            }
        }
    }

    fun redeemLoveCoupon(actor: PartnerUsername, couponId: Long) {
        scope.launch {
            update { s ->
                s.copy(loveCoupons = s.loveCoupons.map { c ->
                    if (c.id == couponId && c.redeemedBy == null) c.copy(redeemedBy = actor, redeemedAt = Instant.now().toString()) else c
                })
            }
        }
    }

    fun addInsideJoke(actor: PartnerUsername, term: String, meaning: String, origin: String) {
        if (term.isBlank() || meaning.isBlank()) return
        scope.launch {
            update { s ->
                val id = s.nextId
                s.copy(insideJokes = listOf(InsideJokeEntry(id, term.trim(), meaning.trim(), origin.trim(), "darija", actor, Instant.now().toString())) + s.insideJokes, nextId = id + 1)
            }
        }
    }

    fun submitPhotoRitual(actor: PartnerUsername, prompt: String, imageUri: String, caption: String) {
        scope.launch {
            update { s ->
                val today = LocalDate.now().toString()
                val existing = s.photoRituals.firstOrNull { it.dateKey == today }
                val sub = PhotoRitualSubmission(imageUri, caption.trim(), Instant.now().toString())
                val nextList = if (existing != null) {
                    s.photoRituals.map { if (it.id == existing.id) it.copy(submissions = it.submissions + (actor to sub)) else it }
                } else {
                    val id = s.nextId
                    listOf(PhotoRitualItem(id, today, prompt, mapOf(actor to sub))) + s.photoRituals
                }
                s.copy(photoRituals = nextList, nextId = s.nextId + 1, workspace = s.workspace.copy(xp = s.workspace.xp + 8))
            }
        }
    }

    fun addTimeCapsule(actor: PartnerUsername, title: String, body: String, unlockDate: String, kind: String, openWhenTag: String) {
        if (title.isBlank() || body.isBlank()) return
        scope.launch {
            update { s ->
                val id = s.nextId
                val item = TimeCapsuleItem(id, actor, title.trim(), body.trim(), unlockDate.ifBlank { LocalDate.now().plusDays(30).toString() }, kind, openWhenTag.trim(), false, Instant.now().toString())
                s.copy(capsules = listOf(item) + s.capsules, nextId = id + 1)
            }
        }
    }

    fun upsertEncyclopedia(owner: PartnerUsername, section: String, key: String, value: String) {
        if (key.isBlank() || value.isBlank()) return
        scope.launch {
            update { s ->
                val id = s.nextId
                val existing = s.encyclopedia.firstOrNull { it.ownerUsername == owner && it.section == section && it.key.equals(key.trim(), ignoreCase = true) }
                val next = if (existing != null) {
                    s.encyclopedia.map { if (it.id == existing.id) it.copy(value = value.trim(), updatedAt = Instant.now().toString()) else it }
                } else {
                    listOf(EncyclopediaEntry(id, owner, section, key.trim(), value.trim(), Instant.now().toString())) + s.encyclopedia
                }
                s.copy(encyclopedia = next, nextId = id + 1)
            }
        }
    }

    // ==================== PLANNER, MOROCCO & CARE ====================

    fun addCalendarEvent(actor: PartnerUsername, title: String, dateKey: String, timeStr: String, category: String, privacy: String) {
        if (title.isBlank()) return
        scope.launch {
            update { s ->
                val id = s.nextId
                s.copy(calendar = listOf(CalendarEventItem(id, actor, title.trim(), dateKey.ifBlank { LocalDate.now().toString() }, timeStr.ifBlank { "19:00" }, category, privacy, Instant.now().toString())) + s.calendar, nextId = id + 1)
            }
        }
    }

    fun addTask(actor: PartnerUsername, title: String, listType: String) {
        if (title.isBlank()) return
        scope.launch {
            update { s ->
                val id = s.nextId
                s.copy(tasks = listOf(SharedTaskItem(id, actor, title.trim(), listType, false, Instant.now().toString())) + s.tasks, nextId = id + 1)
            }
        }
    }

    fun toggleTask(taskId: Long) {
        scope.launch {
            update { s ->
                s.copy(tasks = s.tasks.map { if (it.id == taskId) it.copy(completed = !it.completed) else it })
            }
        }
    }

    fun addNote(actor: PartnerUsername, title: String, content: String) {
        if (title.isBlank()) return
        scope.launch {
            update { s ->
                val id = s.nextId
                s.copy(notes = listOf(SharedNoteItem(id, actor, title.trim(), content.trim(), false, Instant.now().toString())) + s.notes, nextId = id + 1)
            }
        }
    }

    fun addExpense(actor: PartnerUsername, title: String, amount: Double, currency: String, category: String) {
        if (title.isBlank() || amount <= 0) return
        scope.launch {
            update { s ->
                val id = s.nextId
                s.copy(expenses = listOf(ExpenseItem(id, actor, title.trim(), amount, currency, category, "shared_50_50", LocalDate.now().toString(), Instant.now().toString())) + s.expenses, nextId = id + 1)
            }
        }
    }

    fun addWishlistItem(actor: PartnerUsername, targetFor: PartnerUsername, isSecret: Boolean, title: String, price: String, notes: String) {
        if (title.isBlank()) return
        scope.launch {
            update { s ->
                val id = s.nextId
                s.copy(wishlist = listOf(WishlistGiftItem(id, actor, targetFor, isSecret, title.trim(), price.trim(), notes.trim(), false, Instant.now().toString())) + s.wishlist, nextId = id + 1)
            }
        }
    }

    fun toggleWishlistPurchased(itemId: Long) {
        scope.launch {
            update { s ->
                s.copy(wishlist = s.wishlist.map { if (it.id == itemId) it.copy(purchased = !it.purchased) else it })
            }
        }
    }

    fun addBucketItem(actor: PartnerUsername, title: String, category: String) {
        if (title.isBlank()) return
        scope.launch {
            update { s ->
                val id = s.nextId
                s.copy(bucketList = listOf(BucketListItem(id, actor, title.trim(), category, false, Instant.now().toString())) + s.bucketList, nextId = id + 1)
            }
        }
    }

    fun toggleBucketItem(itemId: Long) {
        scope.launch {
            update { s ->
                s.copy(bucketList = s.bucketList.map { if (it.id == itemId) it.copy(completed = !it.completed) else it })
            }
        }
    }

    fun addWatchMedia(actor: PartnerUsername, title: String, kind: String, progress: String) {
        if (title.isBlank()) return
        scope.launch {
            update { s ->
                val id = s.nextId
                s.copy(watchMedia = listOf(WatchMediaItem(id, actor, title.trim(), kind, "watchlist", progress.trim(), Instant.now().toString())) + s.watchMedia, nextId = id + 1)
            }
        }
    }

    fun addRadioTrack(actor: PartnerUsername, title: String, artist: String, note: String) {
        if (title.isBlank()) return
        scope.launch {
            update { s ->
                val id = s.nextId
                s.copy(radioTracks = listOf(RadioTrackItem(id, actor, title.trim(), artist.trim(), note.trim(), Instant.now().toString())) + s.radioTracks, nextId = id + 1)
            }
        }
    }

    fun addRecipe(actor: PartnerUsername, title: String, ingredientsCsv: String, instructions: String) {
        if (title.isBlank()) return
        scope.launch {
            update { s ->
                val id = s.nextId
                val list = ingredientsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                s.copy(recipes = listOf(RecipeItem(id, actor, title.trim(), list, instructions.trim(), Instant.now().toString())) + s.recipes, nextId = id + 1)
            }
        }
    }

    fun pushRecipeIngredientsToGrocery(actor: PartnerUsername, recipe: RecipeItem) {
        scope.launch {
            update { s ->
                var nextId = s.nextId
                val added = recipe.ingredients.map { ing ->
                    SharedTaskItem(nextId++, actor, "$ing (${recipe.title})", "grocery", false, Instant.now().toString())
                }
                s.copy(tasks = added + s.tasks, nextId = nextId)
            }
        }
    }

    fun addLoveMapPlace(actor: PartnerUsername, title: String, city: String, lat: Double, lng: Double, note: String) {
        if (title.isBlank()) return
        scope.launch {
            update { s ->
                val id = s.nextId
                s.copy(loveMapPlaces = listOf(LoveMapPlace(id, actor, title.trim(), city.trim(), lat, lng, LocalDate.now().toString(), note.trim())) + s.loveMapPlaces, nextId = id + 1)
            }
        }
    }

    fun toggleMoroccoVisited(slug: String) {
        scope.launch {
            update { s ->
                val cur = s.connection.moroccoVisitedCities
                val next = if (slug in cur) cur - slug else cur + slug
                s.copy(connection = s.connection.copy(moroccoVisitedCities = next))
            }
        }
    }

    fun toggleMoroccoDish(id: String) {
        scope.launch {
            update { s ->
                val cur = s.connection.moroccoTriedDishes
                val next = if (id in cur) cur - id else cur + id
                s.copy(connection = s.connection.copy(moroccoTriedDishes = next))
            }
        }
    }

    fun triggerThinkingOfYou(actor: PartnerUsername) {
        scope.launch {
            update { s ->
                val map = s.connection.thinkingOfYouCount
                val cur = map[actor] ?: 0
                s.copy(
                    connection = s.connection.copy(
                        thinkingOfYouCount = map + (actor to (cur + 1)),
                        lastTouchAt = s.connection.lastTouchAt + (actor to Instant.now().toString())
                    )
                )
            }
        }
    }

    fun toggleFocusMode(actor: PartnerUsername, label: String) {
        scope.launch {
            update { s ->
                val active = !s.connection.focusActive
                s.copy(
                    connection = s.connection.copy(
                        focusActive = active,
                        focusStartedBy = if (active) actor else null,
                        focusLabel = label.ifBlank { "Quiet Co-Study" }
                    )
                )
            }
        }
    }

    // ==================== IMANE CYCLE & CARE ====================

    fun logCyclePeriod(startDate: String, endDate: String?, flow: String, notes: String) {
        if (startDate.isBlank()) return
        scope.launch {
            update(PartnerUsername.IMANE, "cycle", "Period log added") { s ->
                val id = s.nextId
                val entry = CyclePeriodLog(id, startDate.trim(), endDate?.takeIf { it.isNotBlank() }, flow, notes.trim(), Instant.now().toString())
                s.copy(cyclePeriods = listOf(entry) + s.cyclePeriods, nextId = id + 1)
            }
        }
    }

    fun logCycleWellness(pain: Int, energy: Int, sleep: Double, water: Int, symptoms: List<String>, support: String, privateNote: String) {
        scope.launch {
            update(PartnerUsername.IMANE, "cycle", "Wellness log added") { s ->
                val id = s.nextId
                val entry = CycleWellnessLog(id, LocalDate.now().toString(), pain, energy, sleep, water, symptoms, support.trim(), privateNote.trim(), Instant.now().toString())
                s.copy(cycleWellness = listOf(entry) + s.cycleWellness, nextId = id + 1)
            }
        }
    }

    fun logHabit(owner: PartnerUsername, water: Int, sleep: Double, walkMin: Int, note: String) {
        scope.launch {
            update { s ->
                val id = s.nextId
                val h = HabitLogItem(id, owner, LocalDate.now().toString(), water, sleep, walkMin, note.trim())
                s.copy(habits = listOf(h) + s.habits, nextId = id + 1)
            }
        }
    }

    fun saveEmergencyCard(owner: PartnerUsername, card: EmergencyCardData) {
        scope.launch {
            update(owner, "emergency", "Emergency card updated") { s ->
                s.copy(emergencyCards = s.emergencyCards + (owner to card.copy(ownerUsername = owner, updatedAt = Instant.now().toString())))
            }
        }
    }

    fun addSupportReflection(actor: PartnerUsername, kind: String, title: String, body: String) {
        if (title.isBlank() || body.isBlank()) return
        scope.launch {
            update { s ->
                val id = s.nextId
                s.copy(supportReflections = listOf(SupportReflectionItem(id, actor, kind, title.trim(), body.trim(), false, Instant.now().toString())) + s.supportReflections, nextId = id + 1)
            }
        }
    }

    fun exportPortableBackupJson(): String {
        return json.encodeToString(_state.value)
    }

    fun applyCloudSnapshotIfNewer(payloadJson: String) {
        if (payloadJson.isBlank()) return
        scope.launch {
            runCatching { json.decodeFromString<UniverseState>(payloadJson) }.getOrNull()?.let { remote ->
                update { current ->
                    // Preserve active local viewer choice while merging richer cloud data cleanly
                    remote.copy(activeViewer = current.activeViewer)
                }
            }
        }
    }

    // ==================== WAKE REQUESTS, EMERGENCY ALARMS & WAKE STREAKS ====================

    fun sendWakeAlarm(
        sender: PartnerUsername,
        target: PartnerUsername,
        eventType: String,
        targetTime: String,
        ringToneLabel: String,
        note: String
    ) {
        scope.launch {
            update(sender, "wake_alarm", "$eventType to ${target.displayName} @ $targetTime") { s ->
                val id = s.nextId
                val cleanType = if (eventType == "emergency_alarm") "emergency_alarm" else "wake_request"
                val alarm = WakeAlarmEvent(
                    id = id,
                    senderUsername = sender,
                    targetUsername = target,
                    eventType = cleanType,
                    targetTime = targetTime.ifBlank { "07:30" },
                    ringToneLabel = ringToneLabel.ifBlank { "Warm Sunrise" },
                    note = note.trim().ifBlank {
                        if (cleanType == "emergency_alarm") "Urgent wake-up from ${sender.displayName}!"
                        else "Good morning! Time to shine."
                    },
                    status = "pending",
                    snoozeCount = 0,
                    createdAt = Instant.now().toString()
                )
                val chatPing = ChatMessage(
                    id = id + 1,
                    clientMessageId = "wake_${id}",
                    senderUsername = sender,
                    kind = "affection",
                    body = if (cleanType == "emergency_alarm") {
                        "🚨 Emergency Wake Alarm sent to ${target.displayName}: ${alarm.note}"
                    } else {
                        "⏰ Wake-Me-Up Request for ${alarm.targetTime} (${alarm.ringToneLabel}): ${alarm.note}"
                    },
                    createdAt = Instant.now().toString()
                )
                s.copy(
                    wakeAlarms = (listOf(alarm) + s.wakeAlarms).take(60),
                    messages = s.messages + chatPing,
                    nextId = id + 2
                )
            }
        }
    }

    fun snoozeWakeAlarm(alarmId: Long) {
        scope.launch {
            update { s ->
                val updated = s.wakeAlarms.map { a ->
                    if (a.id != alarmId) a
                    else a.copy(status = "snoozed", snoozeCount = a.snoozeCount + 1)
                }
                s.copy(wakeAlarms = updated)
            }
        }
    }

    fun resolveWakeAlarm(alarmId: Long, acknowledge: Boolean, actor: PartnerUsername) {
        scope.launch {
            update(actor, "wake_alarm", if (acknowledge) "Wake alarm acknowledged" else "Wake alarm dismissed") { s ->
                val now = Instant.now().toString()
                val updatedAlarms = s.wakeAlarms.map { a ->
                    if (a.id != alarmId) a
                    else a.copy(
                        status = if (acknowledge) "acknowledged" else "dismissed",
                        acknowledgedAt = if (acknowledge) now else null
                    )
                }
                if (!acknowledge) {
                    s.copy(wakeAlarms = updatedAlarms)
                } else {
                    val (nextStreaks, rewardXp, rewardCoins) = advanceWakeStreak(s.wakeStreaks, actor, "wake_alarm")
                    s.copy(
                        wakeAlarms = updatedAlarms,
                        wakeStreaks = nextStreaks,
                        workspace = s.workspace.copy(
                            xp = s.workspace.xp + rewardXp,
                            coins = s.workspace.coins + rewardCoins
                        )
                    )
                }
            }
        }
    }

    fun checkInMorningWake(actor: PartnerUsername) {
        scope.launch {
            update(actor, "wake_streak", "${actor.displayName} checked in awake") { s ->
                val (nextStreaks, rewardXp, rewardCoins) = advanceWakeStreak(s.wakeStreaks, actor, "morning_checkin")
                s.copy(
                    wakeStreaks = nextStreaks,
                    workspace = s.workspace.copy(
                        xp = s.workspace.xp + rewardXp,
                        coins = s.workspace.coins + rewardCoins
                    )
                )
            }
        }
    }

    private fun advanceWakeStreak(
        stats: WakeStreakStats,
        actor: PartnerUsername,
        source: String
    ): Triple<WakeStreakStats, Int, Int> {
        val today = LocalDate.now()
        val todayKey = today.toString()
        val yesterdayKey = today.minusDays(1).toString()
        var xpGain = 0
        var coinGain = 0

        var iStreak = stats.idrissStreak
        var iBest = stats.idrissBest
        var iLast = stats.idrissLastDateKey

        var mStreak = stats.imaneStreak
        var mBest = stats.imaneBest
        var mLast = stats.imaneLastDateKey

        if (actor == PartnerUsername.IDRISS && iLast != todayKey) {
            iStreak = if (iLast == yesterdayKey) iStreak + 1 else 1
            iBest = max(iBest, iStreak)
            iLast = todayKey
            xpGain += 12
            coinGain += 6
        } else if (actor == PartnerUsername.IMANE && mLast != todayKey) {
            mStreak = if (mLast == yesterdayKey) mStreak + 1 else 1
            mBest = max(mBest, mStreak)
            mLast = todayKey
            xpGain += 12
            coinGain += 6
        }

        var mutual = stats.mutualStreak
        var mutualBest = stats.mutualBest
        var mutualLast = stats.lastMutualDateKey

        if (iLast == todayKey && mLast == todayKey && mutualLast != todayKey) {
            mutual = if (mutualLast == yesterdayKey) mutual + 1 else 1
            mutualBest = max(mutualBest, mutual)
            mutualLast = todayKey
            xpGain += 20
            coinGain += 10
        }

        val logEntry = "$todayKey|${actor.id}|${Instant.now().toString().substring(11, 16)}|$source"
        val nextHistory = (listOf(logEntry) + stats.historyLog).distinct().take(30)

        return Triple(
            WakeStreakStats(
                idrissStreak = iStreak,
                idrissBest = iBest,
                idrissLastDateKey = iLast,
                imaneStreak = mStreak,
                imaneBest = mBest,
                imaneLastDateKey = mLast,
                mutualStreak = mutual,
                mutualBest = mutualBest,
                lastMutualDateKey = mutualLast,
                historyLog = nextHistory
            ),
            xpGain,
            coinGain
        )
    }

    // ==================== CHAT, JOURNAL TRASH & ACCESSIBILITY EXTENSIONS ====================

    fun editMessage(messageId: Long, newBody: String) {
        val clean = newBody.trim()
        if (clean.isEmpty()) return
        scope.launch {
            update { s ->
                s.copy(
                    messages = s.messages.map { m ->
                        if (m.id != messageId) m
                        else m.copy(
                            editHistory = (m.editHistory + m.body).takeLast(5),
                            body = clean,
                            editedAt = Instant.now().toString()
                        )
                    }
                )
            }
        }
    }

    fun sendExtendedMessage(
        sender: PartnerUsername,
        kind: String,
        body: String,
        mediaUri: String? = null,
        viewOnce: Boolean = false,
        scheduledFor: String? = null
    ) {
        scope.launch {
            update { s ->
                val id = s.nextId
                val msg = ChatMessage(
                    id = id,
                    clientMessageId = "msg_$id",
                    senderUsername = sender,
                    kind = kind,
                    body = body,
                    mediaUri = mediaUri,
                    scheduledFor = scheduledFor?.takeIf { it.isNotBlank() },
                    viewOnce = viewOnce,
                    createdAt = Instant.now().toString()
                )
                s.copy(
                    messages = s.messages + msg,
                    workspace = s.workspace.copy(xp = s.workspace.xp + 2, coins = s.workspace.coins + 1),
                    nextId = id + 1
                )
            }
        }
    }

    fun markViewOnceViewed(messageId: Long) {
        scope.launch {
            update { s ->
                s.copy(
                    messages = s.messages.map { m ->
                        if (m.id == messageId && m.viewOnce) m.copy(viewedByRecipient = true, body = "View-once opened")
                        else m
                    }
                )
            }
        }
    }

    fun saveMessageTranslation(messageId: Long, translated: String) {
        scope.launch {
            update { s ->
                s.copy(
                    messages = s.messages.map { m ->
                        if (m.id == messageId) m.copy(translatedText = translated) else m
                    }
                )
            }
        }
    }

    fun setChatWallpaper(wallpaperId: String) {
        scope.launch {
            update { s -> s.copy(workspace = s.workspace.copy(chatWallpaperId = wallpaperId)) }
        }
    }

    fun logCallSession(caller: PartnerUsername, kind: String, durationSec: Int, status: String) {
        scope.launch {
            update { s ->
                val id = s.nextId
                val entry = CallHistoryEntry(id, caller, caller.partner(), kind, durationSec, status, Instant.now().toString())
                s.copy(callHistory = (listOf(entry) + s.callHistory).take(40), nextId = id + 1)
            }
        }
    }

    fun softDeleteJournal(journalId: Long, delete: Boolean) {
        scope.launch {
            update { s ->
                s.copy(journals = s.journals.map { j -> if (j.id == journalId) j.copy(deleted = delete) else j })
            }
        }
    }

    fun addSubscription(owner: PartnerUsername, name: String, amountMad: Double, cycle: String, renewalDate: String) {
        if (name.isBlank() || amountMad <= 0) return
        scope.launch {
            update { s ->
                val id = s.nextId
                val item = SubscriptionItem(id, owner, name.trim(), amountMad, cycle.ifBlank { "Monthly" }, renewalDate.trim(), owner)
                s.copy(subscriptions = listOf(item) + s.subscriptions, nextId = id + 1)
            }
        }
    }

    fun addSavingsGoal(title: String, targetMad: Double, emoji: String) {
        if (title.isBlank() || targetMad <= 0) return
        scope.launch {
            update { s ->
                val id = s.nextId
                val g = SavingsGoalItem(id, title.trim(), targetMad, 0.0, emoji.ifBlank { "🏦" })
                s.copy(savingsGoals = listOf(g) + s.savingsGoals, nextId = id + 1)
            }
        }
    }

    fun contributeSavingsGoal(goalId: Long, amountMad: Double) {
        if (amountMad <= 0) return
        scope.launch {
            update { s ->
                s.copy(
                    savingsGoals = s.savingsGoals.map { g ->
                        if (g.id == goalId) g.copy(savedMad = g.savedMad + amountMad) else g
                    }
                )
            }
        }
    }

    fun addDecision(title: String, prosCsv: String, consCsv: String) {
        if (title.isBlank()) return
        scope.launch {
            update { s ->
                val id = s.nextId
                val pros = prosCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                val cons = consCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                val d = DecisionItem(id, title.trim(), pros, cons, createdAt = Instant.now().toString())
                s.copy(decisions = listOf(d) + s.decisions, nextId = id + 1)
            }
        }
    }

    fun voteDecision(decisionId: Long, actor: PartnerUsername, vote: String) {
        scope.launch {
            update { s ->
                s.copy(
                    decisions = s.decisions.map { d ->
                        if (d.id == decisionId) d.copy(votes = d.votes + (actor to vote)) else d
                    }
                )
            }
        }
    }

    fun setRamadanMode(user: PartnerUsername, enabled: Boolean) {
        scope.launch {
            update { s ->
                val w = s.workspace
                s.copy(
                    workspace = w.copy(
                        ramadanMode = w.ramadanMode + (user to enabled)
                    )
                )
            }
        }
    }

    fun addRamadanGoal(owner: PartnerUsername, title: String) {
        if (title.isBlank()) return
        scope.launch {
            update { s ->
                val id = s.nextId
                val r = RamadanGoalItem(id, owner, title.trim(), false)
                s.copy(ramadanGoals = listOf(r) + s.ramadanGoals, nextId = id + 1)
            }
        }
    }

    fun toggleRamadanGoal(goalId: Long) {
        scope.launch {
            update { s ->
                s.copy(ramadanGoals = s.ramadanGoals.map { if (it.id == goalId) it.copy(completed = !it.completed) else it })
            }
        }
    }

    fun updateAccessibilityPrefs(
        fontScale: Float? = null,
        soundEffects: Boolean? = null,
        haptics: Boolean? = null,
        appLockPin: String? = null,
        clearAppLockPin: Boolean = false,
        biometricLock: Boolean? = null,
        screenCaptureRestricted: Boolean? = null
    ) {
        scope.launch {
            update { s ->
                val w = s.workspace
                s.copy(
                    workspace = w.copy(
                        fontScale = fontScale?.coerceIn(0.85f, 1.35f) ?: w.fontScale,
                        soundEffectsEnabled = soundEffects ?: w.soundEffectsEnabled,
                        hapticsEnabled = haptics ?: w.hapticsEnabled,
                        appLockPin = if (clearAppLockPin) null else (appLockPin ?: w.appLockPin),
                        biometricLockEnabled = biometricLock ?: w.biometricLockEnabled,
                        screenCaptureRestricted = screenCaptureRestricted ?: w.screenCaptureRestricted
                    )
                )
            }
        }
    }

    fun setFontPreset(user: PartnerUsername, preset: FontPreset) {
        scope.launch {
            update { s ->
                s.copy(
                    workspace = s.workspace.copy(
                        perUserFontPreset = s.workspace.perUserFontPreset + (user to preset)
                    )
                )
            }
        }
    }

    fun toggleDashboardModule(moduleId: String) {
        scope.launch {
            update { s ->
                val cur = s.workspace.hiddenDashboardModules
                val next = if (moduleId in cur) cur - moduleId else cur + moduleId
                s.copy(workspace = s.workspace.copy(hiddenDashboardModules = next))
            }
        }
    }

    fun moveDashboardModule(moduleId: String, direction: Int) {
        scope.launch {
            update { s ->
                val list = s.workspace.dashboardOrder.toMutableList()
                val idx = list.indexOf(moduleId)
                val target = idx + direction
                if (idx != -1 && target in list.indices) {
                    val tmp = list[target]
                    list[target] = list[idx]
                    list[idx] = tmp
                }
                s.copy(workspace = s.workspace.copy(dashboardOrder = list))
            }
        }
    }

    fun setPartnerPhone(user: PartnerUsername, phone: String) {
        scope.launch {
            update { s ->
                s.copy(
                    workspace = s.workspace.copy(
                        partnerPhoneNumbers = s.workspace.partnerPhoneNumbers + (user to phone.trim())
                    )
                )
            }
        }
    }

    fun sendDisappearingMessage(sender: PartnerUsername, body: String, ttlMinutes: Int) {
        if (body.isBlank()) return
        scope.launch {
            update { s ->
                val id = s.nextId
                val expiresAt = System.currentTimeMillis() + ttlMinutes * 60_000L
                val msg = ChatMessage(
                    id = id,
                    clientMessageId = "msg_$id",
                    senderUsername = sender,
                    kind = "text",
                    body = body.trim(),
                    expiresAtEpochMs = expiresAt,
                    createdAt = Instant.now().toString()
                )
                s.copy(
                    messages = s.messages + msg,
                    workspace = s.workspace.copy(xp = s.workspace.xp + 2, coins = s.workspace.coins + 1),
                    nextId = id + 1
                )
            }
        }
    }

    fun purgeExpiredMessages() {
        val now = System.currentTimeMillis()
        scope.launch {
            update { s ->
                val hasExpired = s.messages.any { it.expiresAtEpochMs != null && it.expiresAtEpochMs <= now }
                if (!hasExpired) s
                else s.copy(messages = s.messages.filterNot { it.expiresAtEpochMs != null && it.expiresAtEpochMs <= now })
            }
        }
    }

    fun importPortableBackupJson(rawJson: String): Boolean {
        return runCatching {
            val parsed = json.decodeFromString<UniverseState>(rawJson)
            scope.launch {
                update { current ->
                    parsed.copy(activeViewer = current.activeViewer)
                }
            }
            true
        }.getOrDefault(false)
    }

    fun wipePersonalPrivateData(owner: PartnerUsername) {
        scope.launch {
            update(owner, "privacy", "${owner.displayName} erased personal private records") { s ->
                s.copy(
                    journals = s.journals.filterNot { it.authorUsername == owner && it.visibility == "private" },
                    vaultDocuments = s.vaultDocuments.filterNot { it.ownerUsername == owner && it.visibility == "private" },
                    emergencyCards = s.emergencyCards - owner,
                    cyclePeriods = if (owner == PartnerUsername.IMANE) emptyList() else s.cyclePeriods,
                    cycleWellness = if (owner == PartnerUsername.IMANE) emptyList() else s.cycleWellness
                )
            }
        }
    }

    fun logNotificationHistory(category: String, title: String, body: String) {
        scope.launch {
            update { s ->
                val id = s.nextId
                val entry = NotificationLogEntry(id, category, title, body, Instant.now().toString())
                s.copy(
                    notificationLogs = (listOf(entry) + s.notificationLogs).take(60),
                    nextId = id + 1
                )
            }
        }
    }

    fun saveMealPlan(dayOfWeek: String, mealName: String, note: String, actor: PartnerUsername) {
        if (mealName.isBlank()) return
        scope.launch {
            update { s ->
                val entry = MealPlanEntry(dayOfWeek, mealName.trim(), note.trim(), actor)
                s.copy(mealPlans = s.mealPlans + (dayOfWeek to entry))
            }
        }
    }

    fun addAgreement(actor: PartnerUsername, title: String, promiseText: String) {
        if (title.isBlank() || promiseText.isBlank()) return
        scope.launch {
            update { s ->
                val id = s.nextId
                val item = AgreementItem(id, title.trim(), promiseText.trim(), emptyList(), actor, Instant.now().toString())
                s.copy(agreements = listOf(item) + s.agreements, nextId = id + 1)
            }
        }
    }

    fun updateAgreement(id: Long, newPromise: String, actor: PartnerUsername) {
        if (newPromise.isBlank()) return
        scope.launch {
            update { s ->
                s.copy(
                    agreements = s.agreements.map { a ->
                        if (a.id != id) a
                        else a.copy(
                            versionHistory = (a.versionHistory + a.promiseText).takeLast(8),
                            promiseText = newPromise.trim(),
                            updatedBy = actor,
                            updatedAt = Instant.now().toString()
                        )
                    }
                )
            }
        }
    }

    fun addTravelPlan(actor: PartnerUsername, destination: String, startDate: String, endDate: String, budgetMad: Double, notes: String) {
        if (destination.isBlank()) return
        scope.launch {
            update { s ->
                val id = s.nextId
                val tp = TravelPlanItem(id, actor, destination.trim(), startDate.trim(), endDate.trim(), budgetMad, notes.trim(), Instant.now().toString())
                s.copy(travelPlans = listOf(tp) + s.travelPlans, nextId = id + 1)
            }
        }
    }

    // ==================== PERIOD EXTENSIONS, TELEMETRY, CALLS & SECURITY ====================

    fun deleteCyclePeriod(periodId: Long) {
        scope.launch {
            update(PartnerUsername.IMANE, "cycle", "Period entry deleted") { s ->
                s.copy(cyclePeriods = s.cyclePeriods.filterNot { it.id == periodId })
            }
        }
    }

    /** Corrects a past period entry in place, keeping its id and creation time. */
    fun updateCyclePeriod(periodId: Long, startDate: String, endDate: String?, flow: String, notes: String) {
        if (startDate.isBlank()) return
        scope.launch {
            update(PartnerUsername.IMANE, "cycle", "Period entry corrected") { s ->
                s.copy(cyclePeriods = s.cyclePeriods.map { p ->
                    if (p.id == periodId) p.copy(
                        startDate = startDate.trim(),
                        endDate = endDate?.takeIf { it.isNotBlank() }?.trim(),
                        flow = flow,
                        notes = notes.trim()
                    ) else p
                })
            }
        }
    }

    fun deleteAllCycleData() {
        scope.launch {
            update(PartnerUsername.IMANE, "cycle", "All cycle & comfort records erased") { s ->
                s.copy(cyclePeriods = emptyList(), cycleWellness = emptyList())
            }
        }
    }

    fun setPeriodRemindersEnabled(enabled: Boolean) {
        scope.launch {
            update { s ->
                s.copy(workspace = s.workspace.copy(periodRemindersEnabled = enabled))
            }
        }
    }

    fun setScheduledRemindersEnabled(enabled: Boolean) {
        scope.launch {
            update { s ->
                s.copy(workspace = s.workspace.copy(scheduledRemindersEnabled = enabled))
            }
        }
    }

    fun updateBatteryLevel(user: PartnerUsername, percent: Int) {
        scope.launch {
            update { s ->
                s.copy(batteryLevels = s.batteryLevels + (user to percent.coerceIn(0, 100)))
            }
        }
    }

    fun updateWeatherSnapshot(user: PartnerUsername, snapshot: PartnerWeatherSnapshot) {
        scope.launch {
            update { s ->
                s.copy(weatherSnapshots = s.weatherSnapshots + (user to snapshot))
            }
        }
    }

    fun registerCurrentDeviceSession(deviceLabel: String) {
        scope.launch {
            update { s ->
                val now = Instant.now().toString()
                val existing = s.workspace.deviceSessions.filterNot { it.deviceName == deviceLabel }.take(5)
                val current = DeviceSessionRecord(
                    sessionId = "dev_${deviceLabel.hashCode()}",
                    deviceName = deviceLabel,
                    lastSeenAt = now,
                    current = true
                )
                s.copy(
                    workspace = s.workspace.copy(
                        deviceSessions = listOf(current) + existing.map { it.copy(current = false) }
                    )
                )
            }
        }
    }

    fun revokeDeviceSession(sessionId: String) {
        scope.launch {
            update { s ->
                s.copy(
                    workspace = s.workspace.copy(
                        deviceSessions = s.workspace.deviceSessions.filterNot { it.sessionId == sessionId }
                    )
                )
            }
        }
    }

    fun enableTwoFactorWithRecoveryCodes(): List<String> {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val codes = List(6) {
            buildString {
                repeat(4) { append(alphabet.random()) }
                append('-')
                repeat(4) { append(alphabet.random()) }
            }
        }
        scope.launch {
            update(PartnerUsername.IDRISS, "security", "2FA backup recovery codes generated") { s ->
                s.copy(workspace = s.workspace.copy(twoFactorEnabled = true, recoveryCodes = codes))
            }
        }
        return codes
    }

    fun disableTwoFactor() {
        scope.launch {
            update { s ->
                s.copy(workspace = s.workspace.copy(twoFactorEnabled = false, recoveryCodes = emptyList()))
            }
        }
    }

    fun deliverDueScheduledMessages(nowIso: String = Instant.now().toString()): Int {
        var deliveredCount = 0
        scope.launch {
            update { s ->
                val changed = s.messages.any { !it.scheduledFor.isNullOrBlank() && it.scheduledFor <= nowIso }
                if (!changed) s
                else {
                    val nextMsgs = s.messages.map { m ->
                        if (!m.scheduledFor.isNullOrBlank() && m.scheduledFor <= nowIso) {
                            deliveredCount++
                            m.copy(scheduledFor = null, createdAt = nowIso)
                        } else m
                    }
                    s.copy(messages = nextMsgs)
                }
            }
        }
        return deliveredCount
    }

    fun startActiveCall(caller: PartnerUsername, kind: String) {
        scope.launch {
            update { s ->
                s.copy(
                    activeCall = ActiveCallSignal(
                        caller = caller,
                        callee = caller.partner(),
                        kind = kind,
                        startedAtEpochMs = System.currentTimeMillis(),
                        status = "active"
                    )
                )
            }
        }
    }

    fun endActiveCall(durationSec: Int) {
        scope.launch {
            update { s ->
                val call = s.activeCall ?: return@update s
                val id = s.nextId
                val entry = CallHistoryEntry(
                    id = id,
                    caller = call.caller,
                    callee = call.callee,
                    kind = call.kind,
                    durationSec = durationSec.coerceAtLeast(1),
                    status = "completed",
                    createdAt = Instant.now().toString()
                )
                s.copy(
                    activeCall = null,
                    callHistory = (listOf(entry) + s.callHistory).take(40),
                    nextId = id + 1
                )
            }
        }
    }

    fun addHealthConnectHabit(owner: PartnerUsername, steps: Long, sleepHours: Double?) {
        scope.launch {
            update { s ->
                val id = s.nextId
                val walkMins = (steps / 95L).toInt().coerceAtLeast(0)
                val roundedSleep = sleepHours?.let { kotlin.math.round(it * 10.0) / 10.0 } ?: 7.5
                val h = HabitLogItem(
                    id = id,
                    ownerUsername = owner,
                    dateKey = LocalDate.now().toString(),
                    waterGlasses = 6,
                    sleepHours = roundedSleep,
                    walkMinutes = walkMins,
                    note = "Synced via Health Connect ($steps steps)"
                )
                s.copy(habits = listOf(h) + s.habits, nextId = id + 1)
            }
        }
    }

    fun updateJournalBody(journalId: Long, newBody: String) {
        scope.launch {
            update { s ->
                s.copy(journals = s.journals.map { if (it.id == journalId) it.copy(body = newBody) else it })
            }
        }
    }

    /** Runs a state change on the repository scope; used by feature modules in separate files. */
    fun launchUpdate(
        auditActor: PartnerUsername? = null,
        auditCategory: String? = null,
        auditSummary: String? = null,
        transform: (UniverseState) -> UniverseState
    ) {
        scope.launch { update(auditActor, auditCategory, auditSummary, transform) }
    }
}
