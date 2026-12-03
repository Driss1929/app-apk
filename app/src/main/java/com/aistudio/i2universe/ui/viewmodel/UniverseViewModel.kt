package com.aistudio.i2universe.ui.viewmodel

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.PlaybackParams
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aistudio.i2universe.data.UniverseRepository
import com.aistudio.i2universe.domain.*
import com.aistudio.i2universe.firebase.AiUiState
import com.aistudio.i2universe.firebase.CoupleAiRepository
import com.aistudio.i2universe.firebase.CoupleWorkspaceDoc
import com.aistudio.i2universe.firebase.FirestoreCoupleRepository
import com.aistudio.i2universe.firebase.UserAccountDoc
import com.aistudio.i2universe.firebase.WakeEventDoc
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import kotlin.math.abs

sealed interface CloudSyncStatus {
    data object Loading : CloudSyncStatus
    data class Synced(val workspace: CoupleWorkspaceDoc?, val user: UserAccountDoc?) : CloudSyncStatus
    data class Error(val message: String) : CloudSyncStatus
}

data class UniverseUiState(
    val raw: UniverseState = UniverseState(),
    val viewer: PartnerUsername = PartnerUsername.IDRISS,
    val partner: PartnerUsername = PartnerUsername.IMANE,
    val lang: LanguageCode = LanguageCode.EN,
    val experienceMode: ExperienceMode = ExperienceMode.UNIVERSE,
    val connectionMode: ConnectionMode = ConnectionMode.TOGETHER,
    val themePreset: ThemePreset = ThemePreset.ROMANTIC_CREAM,
    val fontPreset: FontPreset = FontPreset.CLASSIC_FRAUNCES,
    val darkTheme: Boolean = false,
    val chapters: List<ChapterMeta> = emptyList(),
    val questionsByChapter: Map<Int, List<QuestionSeed>> = emptyMap(),
    val extras: ExtrasBundle? = null,
    val authorizedDistance: AuthorizedDistanceResult = AuthorizedDistanceResult(false, "Sharing paused"),
    val dailyQuestionIndex: Int = 0,
    val currentDailyQuestion: DailyQuestionSeed? = null,
    val currentChallenge: SurpriseChallengeSeed? = null,
    val visibleJournals: List<JournalEntry> = emptyList(),
    val trashedJournals: List<JournalEntry> = emptyList(),
    val visibleVaultDocs: List<VaultDocument> = emptyList(),
    val visibleWishlist: List<WishlistGiftItem> = emptyList(),
    val visibleGames: List<MultiplayerGameSession> = emptyList(),
    val imaneCycleInsights: CycleInsights = CycleEngine.computeInsights(emptyList()),
    val idrissCycleView: PartnerCycleSummary = PartnerCycleSummary(sharedAny = false, disclaimer = ""),
    val unlockedAchievementKeys: Set<String> = emptySet(),
    val isRecordingVoice: Boolean = false,
    val recordingWaveform: List<Float> = emptyList(),
    val playingAudioUri: String? = null,
    val playbackProgressFraction: Float = 0f,
    val playbackSpeed: Float = 1.0f,
    val statusBanner: String? = null,
    val cloudSyncStatus: CloudSyncStatus = CloudSyncStatus.Loading,
    val cloudWakeEvents: List<WakeEventDoc> = emptyList(),
    val activeIncomingAlarm: WakeAlarmEvent? = null,
    val aiUiState: AiUiState = AiUiState.Idle
)

@OptIn(ExperimentalCoroutinesApi::class)
class UniverseViewModel(
    val repo: UniverseRepository,
    val cloudRepo: FirestoreCoupleRepository,
    val aiRepo: CoupleAiRepository,
    val currentUid: String
) : ViewModel() {

    private val _recording = MutableStateFlow(false)
    private val _waveform = MutableStateFlow<List<Float>>(emptyList())
    private val _playingUri = MutableStateFlow<String?>(null)
    private val _playbackProgress = MutableStateFlow(0f)
    private val _playbackSpeed = MutableStateFlow(1.0f)
    private val _banner = MutableStateFlow<String?>(null)

    private var mediaRecorder: MediaRecorder? = null
    private var recordingFile: File? = null
    private var mediaPlayer: MediaPlayer? = null
    private var audioMonitorJob: kotlinx.coroutines.Job? = null

    private val chapters by lazy { repo.content.chapters }
    private val questionsByChapter by lazy { repo.content.questionsByChapter }
    private val extras by lazy { repo.content.extras }

    init {
        viewModelScope.launch {
            repo.deliverDueScheduledMessages()
            val boot = cloudRepo.bootstrapUserAndWorkspace(repo.state.value.workspace.coupleNickname)
            boot.onFailure { e ->
                _banner.value = "Cloud sync notice: ${e.localizedMessage ?: "offline mode active"}"
            }
        }
    }

    private val cloudSyncFlow: StateFlow<CloudSyncStatus> = combine(
        cloudRepo.observeWorkspaces(currentUid),
        cloudRepo.observeUserAccount(currentUid)
    ) { workspaces, user ->
        CloudSyncStatus.Synced(workspaces.firstOrNull(), user) as CloudSyncStatus
    }.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        emit(CloudSyncStatus.Error(rootError.localizedMessage ?: "Failed to sync cloud workspace"))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), CloudSyncStatus.Loading)

    private val cloudWakeFlow: StateFlow<List<WakeEventDoc>> = cloudSyncFlow
        .map { status -> (status as? CloudSyncStatus.Synced)?.workspace?.id.orEmpty() }
        .distinctUntilChanged()
        .flatMapLatest { wsId ->
            if (wsId.isBlank()) flowOf(emptyList())
            else cloudRepo.observeWakeEvents(currentUid, wsId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    private val audioMetaFlow = combine(_waveform, _playbackProgress) { wave, prog -> wave to prog }

    private val primaryStateFlow = combine(
        repo.state,
        _recording,
        _playingUri,
        _playbackSpeed,
        _banner
    ) { raw, rec, playUri, speed, banner ->
        PrimarySlice(raw, rec, playUri, speed, banner)
    }

    val uiState: StateFlow<UniverseUiState> = combine(
        primaryStateFlow,
        audioMetaFlow,
        cloudSyncFlow,
        cloudWakeFlow,
        aiRepo.aiState
    ) { slice, audioMeta, cloudStatus, cloudWakes, aiState ->
        val raw = slice.raw
        val viewer = raw.activeViewer
        val partner = viewer.partner()
        val lang = raw.workspace.perUserLanguage[viewer] ?: LanguageCode.EN
        val expMode = raw.workspace.perUserMode[viewer] ?: ExperienceMode.UNIVERSE
        val connMode = raw.workspace.perUserConnectionMode[viewer] ?: ConnectionMode.TOGETHER
        val preset = raw.workspace.perUserThemePreset[viewer] ?: ThemePreset.ROMANTIC_CREAM
        val fontPreset = raw.workspace.perUserFontPreset[viewer] ?: FontPreset.CLASSIC_FRAUNCES
        val dark = raw.workspace.perUserDarkTheme[viewer] ?: false

        val dayOfYear = LocalDate.now().dayOfYear
        val dailyPool = extras.dailyQuestions
        val dailyQ = if (dailyPool.isNotEmpty()) dailyPool[abs(dayOfYear) % dailyPool.size] else null
        val challPool = extras.challenges
        val chall = if (challPool.isNotEmpty()) challPool[abs(dayOfYear) % challPool.size] else null

        val insights = CycleEngine.computeInsights(raw.cyclePeriods)
        val imaneConsent = raw.consents[PartnerUsername.IMANE] ?: ConsentSettings()
        val partnerCycle = CycleEngine.filterForPartner(insights, raw.cycleWellness, imaneConsent)

        val incomingAlarm = raw.wakeAlarms.firstOrNull {
            it.targetUsername == viewer && (it.status == "pending" || it.status == "snoozed")
        }

        UniverseUiState(
            raw = raw,
            viewer = viewer,
            partner = partner,
            lang = lang,
            experienceMode = expMode,
            connectionMode = connMode,
            themePreset = preset,
            fontPreset = fontPreset,
            darkTheme = dark,
            chapters = chapters,
            questionsByChapter = questionsByChapter,
            extras = extras,
            authorizedDistance = GeoEngine.computeAuthorizedDistance(viewer, raw.locations, raw.consents),
            dailyQuestionIndex = dayOfYear,
            currentDailyQuestion = dailyQ,
            currentChallenge = chall,
            visibleJournals = PrivacyGuard.filterJournalsForViewer(raw.journals, viewer),
            trashedJournals = raw.journals.filter { it.deleted && it.authorUsername == viewer },
            visibleVaultDocs = PrivacyGuard.filterVaultForViewer(raw.vaultDocuments, viewer),
            visibleWishlist = PrivacyGuard.filterWishlistForViewer(raw.wishlist, viewer),
            visibleGames = raw.games.map { GameEngine.redactForViewer(it, viewer) },
            imaneCycleInsights = insights,
            idrissCycleView = partnerCycle,
            unlockedAchievementKeys = computeUnlockedAchievements(raw),
            isRecordingVoice = slice.rec,
            recordingWaveform = audioMeta.first,
            playingAudioUri = slice.playUri,
            playbackProgressFraction = audioMeta.second,
            playbackSpeed = slice.speed,
            statusBanner = slice.banner,
            cloudSyncStatus = cloudStatus,
            cloudWakeEvents = cloudWakes,
            activeIncomingAlarm = incomingAlarm,
            aiUiState = aiState
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UniverseUiState())

    private data class PrimarySlice(
        val raw: UniverseState,
        val rec: Boolean,
        val playUri: String?,
        val speed: Float,
        val banner: String?
    )

    private fun computeUnlockedAchievements(s: UniverseState): Set<String> {
        val unlocked = mutableSetOf<String>()
        val completedCount = s.chapterProgress.values.count { it.resultsUnlocked }
        if (completedCount >= 1) unlocked.add("first_chapter")
        if (completedCount >= 3) unlocked.add("halfway_there")
        if (completedCount >= 10) unlocked.add("deep_divers")
        if (completedCount >= 50) unlocked.add("universe_explorers")
        if (s.dailyAnswers.values.any { it.size >= 2 }) unlocked.add("daily_spark")
        if (s.memories.isNotEmpty()) unlocked.add("memory_keepers")
        if (s.loveMapPlaces.isNotEmpty() || s.bucketList.isNotEmpty()) unlocked.add("dreamers")
        if (s.completedChallenges.values.any { it.size >= 2 }) unlocked.add("challengers")
        return unlocked
    }

    fun clearBanner() {
        _banner.value = null
    }

    fun showBanner(msg: String) {
        _banner.value = msg
    }

    // ==================== SHARED PHOTOS ====================

    private fun syncedWorkspace() = (cloudSyncFlow.value as? CloudSyncStatus.Synced)?.workspace

    /**
     * Uploads shared photos so they appear on the partner's phone. Call only once the
     * content is actually shared (never for drafts). Videos are skipped.
     */
    fun sharePhotos(context: android.content.Context, uris: List<String>) {
        val ws = syncedWorkspace() ?: return
        val app = context.applicationContext
        viewModelScope.launch {
            val failed = uris.filter { com.aistudio.i2universe.ui.components.PhotoSync.mediaIdOf(it) != null }
                .count { !com.aistudio.i2universe.ui.components.PhotoSync.upload(app, cloudRepo, ws, it) }
            if (failed > 0) _banner.value = "$failed photo(s) couldn't sync yet. They're safe on this phone."
        }
    }

    /** Downloads a partner's photo when it isn't on this phone yet. */
    suspend fun ensurePhoto(context: android.content.Context, uri: String): Boolean =
        com.aistudio.i2universe.ui.components.PhotoSync.ensureLocal(context.applicationContext, cloudRepo, syncedWorkspace()?.id, uri)

    // ==================== CLOUD SYNC & WAKE ALARM BRIDGE ====================

    fun sendWakeAlarmWithSync(
        sender: PartnerUsername,
        target: PartnerUsername,
        eventType: String,
        targetTime: String,
        ringToneLabel: String,
        note: String
    ) {
        repo.sendWakeAlarm(sender, target, eventType, targetTime, ringToneLabel, note)
        val ws = (cloudSyncFlow.value as? CloudSyncStatus.Synced)?.workspace
        if (ws != null && ws.id.isNotBlank()) {
            viewModelScope.launch {
                val res = cloudRepo.sendWakeEvent(
                    workspaceId = ws.id,
                    memberUids = ws.memberUids,
                    senderPartner = sender,
                    targetPartner = target,
                    eventType = eventType,
                    targetTime = targetTime,
                    ringToneLabel = ringToneLabel,
                    note = note
                )
                res.onFailure { e ->
                    _banner.value = "Saved locally; cloud wake alert failed: ${e.localizedMessage}"
                }
            }
        }
        _banner.value = if (eventType == "emergency_alarm") {
            "🚨 Emergency wake alarm triggered for ${target.displayName}!"
        } else {
            "⏰ Wake-me-up request sent for $targetTime."
        }
    }

    fun resolveWakeWithStreakSync(alarmId: Long, acknowledge: Boolean, actor: PartnerUsername) {
        repo.resolveWakeAlarm(alarmId, acknowledge, actor)
        if (acknowledge) {
            _banner.value = "Good morning! Wake streak updated (+XP & coins)."
        }
        syncCurrentWorkspaceNow(quiet = true)
    }

    fun checkInMorningWakeWithSync(actor: PartnerUsername) {
        repo.checkInMorningWake(actor)
        _banner.value = "☀️ Morning wake check-in saved for ${actor.displayName}!"
        syncCurrentWorkspaceNow(quiet = true)
    }

    fun syncCurrentWorkspaceNow(quiet: Boolean = false) {
        val synced = cloudSyncFlow.value as? CloudSyncStatus.Synced ?: return
        val ws = synced.workspace ?: return
        if (ws.id.isBlank()) return
        viewModelScope.launch {
            val s = repo.state.value
            val backupJson = repo.exportPortableBackupJson()
            val res = cloudRepo.syncWorkspaceSnapshot(
                workspaceId = ws.id,
                nickname = s.workspace.coupleNickname,
                coins = s.workspace.coins,
                xp = s.workspace.xp,
                idrissStreak = s.wakeStreaks.idrissStreak,
                imaneStreak = s.wakeStreaks.imaneStreak,
                mutualStreak = s.wakeStreaks.mutualStreak,
                bestMutualStreak = s.wakeStreaks.mutualBest,
                lastMutualDate = s.wakeStreaks.lastMutualDateKey,
                nextRevision = ws.syncRevision + 1L,
                payloadJson = backupJson
            )
            if (!quiet) {
                res.onSuccess { _banner.value = "Cloud workspace synced (rev ${ws.syncRevision + 1L})." }
                res.onFailure { e -> _banner.value = "Cloud sync failed: ${e.localizedMessage}" }
            }
        }
    }

    fun joinPartnerWorkspace(workspaceId: String, inviteCode: String) {
        viewModelScope.launch {
            val synced = cloudSyncFlow.value as? CloudSyncStatus.Synced
            val existingMembers = synced?.workspace?.memberUids ?: listOf(currentUid)
            val res = cloudRepo.joinWorkspaceWithInvite(workspaceId, inviteCode, existingMembers)
            res.onSuccess { _banner.value = "Joined partner workspace!" }
            res.onFailure { e -> _banner.value = "Join failed: ${e.localizedMessage}" }
        }
    }

    // ==================== GEMINI AI LOGIC FEATURES (OPT-IN GATED) ====================

    fun requestAiCompanion(featureTag: String, prompt: String) {
        val viewer = repo.state.value.activeViewer
        val consented = repo.state.value.consents[viewer]?.aiAssistant == true
        if (!consented) {
            _banner.value = "Enable Optional AI Assistant in Privacy Matrix first."
            return
        }
        viewModelScope.launch {
            aiRepo.generateStreamingResponse(featureTag, prompt)
        }
    }

    fun requestAiStructuredDateIdea(contextHint: String) {
        val viewer = repo.state.value.activeViewer
        val consented = repo.state.value.consents[viewer]?.aiAssistant == true
        if (!consented) {
            _banner.value = "Enable Optional AI Assistant in Privacy Matrix first."
            return
        }
        viewModelScope.launch {
            aiRepo.generateStructuredDateIdea(contextHint)
        }
    }

    fun translateChatMessageWithAi(msg: ChatMessage, targetLanguage: String) {
        val viewer = repo.state.value.activeViewer
        val consented = repo.state.value.consents[viewer]?.aiAssistant == true
        if (!consented) {
            _banner.value = "Turn on 'Optional AI Assistant' in Care & Privacy to translate messages."
            return
        }
        viewModelScope.launch {
            val prompt = "Translate this message accurately into $targetLanguage (preserve tone and warmth; return only the translated text): \"${msg.body}\""
            val res = aiRepo.generateStreamingResponse("chat_translate_${msg.id}", prompt)
            res.onSuccess { translated ->
                repo.saveMessageTranslation(msg.id, translated.trim())
            }
        }
    }

    // ==================== LOCATION & VOICE MEDIA ====================

    @SuppressLint("MissingPermission")
    fun captureRealGpsLocation(context: Context, user: PartnerUsername) {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (lm == null) {
            _banner.value = "Location service unavailable on this device."
            return
        }
        val providers = lm.getProviders(true)
        var best: Location? = null
        for (p in providers) {
            val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull() ?: continue
            if (best == null || loc.accuracy < best.accuracy) best = loc
        }
        if (best != null) {
            repo.saveLocationFix(user, best.latitude, best.longitude, best.accuracy.toDouble(), "Device GPS")
            _banner.value = "Real GPS fix saved (${best.accuracy.toInt()}m accuracy)."
        } else {
            _banner.value = "Waiting for device GPS fix. Make sure Location is enabled in settings."
        }
    }

    fun refreshDeviceBatteryAndWeather(context: Context, user: PartnerUsername) {
        val consent = repo.state.value.consents[user] ?: ConsentSettings()
        if (consent.batteryVisibility) {
            com.aistudio.i2universe.ui.components.DeviceAndWeatherHelper.readBatteryPercent(context)?.let { pct ->
                repo.updateBatteryLevel(user, pct)
            }
        }
        val loc = repo.state.value.locations[user]
        if (consent.weatherVisibility && loc != null) {
            viewModelScope.launch {
                val snap = com.aistudio.i2universe.ui.components.DeviceAndWeatherHelper.fetchRealOpenMeteoWeather(
                    loc.lat,
                    loc.lng,
                    user
                )
                if (snap != null) {
                    repo.updateWeatherSnapshot(user, snap)
                    _banner.value = "${snap.emoji} Weather updated: ${snap.temperatureC}°C (${snap.conditionLabel})"
                } else {
                    _banner.value = "Could not fetch live weather right now."
                }
            }
        } else if (!consent.weatherVisibility && !consent.batteryVisibility) {
            _banner.value = "Enable Battery or Live Weather sharing in Consent Matrix first."
        } else if (consent.weatherVisibility && loc == null) {
            _banner.value = "Refresh GPS location first so live weather uses your real coordinates."
        }
    }

    fun startVoiceRecording(context: Context): Boolean {
        return try {
            stopVoiceRecordingInternal(discard = true)
            val dir = File(context.filesDir, "voice_notes").apply { mkdirs() }
            val out = File(dir, "voice_${System.currentTimeMillis()}.m4a")
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(out.absolutePath)
                prepare()
                start()
            }
            mediaRecorder = recorder
            recordingFile = out
            _waveform.value = emptyList()
            _recording.value = true
            audioMonitorJob?.cancel()
            audioMonitorJob = viewModelScope.launch {
                while (_recording.value) {
                    val amp = runCatching { mediaRecorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                    val norm = (amp / 18000f).coerceIn(0.12f, 1.0f)
                    _waveform.value = (_waveform.value + norm).takeLast(24)
                    kotlinx.coroutines.delay(90L)
                }
            }
            true
        } catch (e: Exception) {
            _recording.value = false
            _banner.value = "Microphone unavailable: ${e.message ?: "error"}"
            false
        }
    }

    fun cancelVoiceRecording() {
        stopVoiceRecordingInternal(discard = true)
        _banner.value = "Voice recording cancelled."
    }

    fun stopAndSendVoiceRecording(sender: PartnerUsername) {
        val file = recordingFile
        val ok = stopVoiceRecordingInternal(discard = false)
        if (ok && file != null && file.exists()) {
            repo.sendMessage(
                sender = sender,
                kind = "voice",
                body = "Voice note",
                mediaUri = file.absolutePath,
                durationSec = maxOf(1, (file.length() / 4000L).toInt())
            )
            _banner.value = "Voice note sent."
        }
    }

    private fun stopVoiceRecordingInternal(discard: Boolean): Boolean {
        audioMonitorJob?.cancel()
        audioMonitorJob = null
        return try {
            mediaRecorder?.apply {
                stop()
                release()
            }
            mediaRecorder = null
            _recording.value = false
            _waveform.value = emptyList()
            if (discard) recordingFile?.delete()
            true
        } catch (_: Exception) {
            runCatching { mediaRecorder?.release() }
            mediaRecorder = null
            _recording.value = false
            _waveform.value = emptyList()
            false
        }
    }

    fun toggleAudioPlayback(uri: String) {
        if (_playingUri.value == uri) {
            audioMonitorJob?.cancel()
            runCatching { mediaPlayer?.stop() }
            runCatching { mediaPlayer?.release() }
            mediaPlayer = null
            _playingUri.value = null
            _playbackProgress.value = 0f
            return
        }
        runCatching {
            audioMonitorJob?.cancel()
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setDataSource(uri)
                prepare()
                playbackParams = PlaybackParams().setSpeed(_playbackSpeed.value)
                setOnCompletionListener {
                    audioMonitorJob?.cancel()
                    _playingUri.value = null
                    _playbackProgress.value = 0f
                    release()
                    mediaPlayer = null
                }
                start()
            }
            _playingUri.value = uri
            _playbackProgress.value = 0f
            audioMonitorJob = viewModelScope.launch {
                while (_playingUri.value == uri) {
                    val mp = mediaPlayer
                    if (mp != null && mp.duration > 0) {
                        _playbackProgress.value = (mp.currentPosition.toFloat() / mp.duration.toFloat()).coerceIn(0f, 1f)
                    }
                    kotlinx.coroutines.delay(120L)
                }
            }
        }.onFailure {
            _playingUri.value = null
            _playbackProgress.value = 0f
            _banner.value = "Could not play audio file."
        }
    }

    fun seekAudioTo(fraction: Float) {
        runCatching {
            val mp = mediaPlayer ?: return
            if (mp.duration > 0) {
                val targetMs = (mp.duration * fraction.coerceIn(0f, 1f)).toInt()
                mp.seekTo(targetMs)
                _playbackProgress.value = fraction.coerceIn(0f, 1f)
            }
        }
    }

    fun cyclePlaybackSpeed() {
        val next = when (_playbackSpeed.value) {
            1.0f -> 1.5f
            1.5f -> 2.0f
            else -> 1.0f
        }
        _playbackSpeed.value = next
        runCatching {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) {
                    mp.playbackParams = PlaybackParams().setSpeed(next)
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioMonitorJob?.cancel()
        stopVoiceRecordingInternal(discard = true)
        runCatching { mediaPlayer?.release() }
    }

    class Factory(
        private val repo: UniverseRepository,
        private val cloudRepo: FirestoreCoupleRepository,
        private val aiRepo: CoupleAiRepository,
        private val currentUid: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return UniverseViewModel(repo, cloudRepo, aiRepo, currentUid) as T
        }
    }
}
