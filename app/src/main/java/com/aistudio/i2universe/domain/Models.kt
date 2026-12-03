package com.aistudio.i2universe.domain

import kotlinx.serialization.Serializable

@Serializable
enum class PartnerUsername(val id: String, val displayName: String) {
    IDRISS("idriss", "Idriss"),
    IMANE("imane", "Imane");

    fun partner(): PartnerUsername = if (this == IDRISS) IMANE else IDRISS
}

@Serializable
enum class LanguageCode(val code: String, val label: String) {
    EN("en", "EN"),
    FR("fr", "FR"),
    DARIJA("darija", "Darija"),
    AR("ar", "العربية");

    val isRtl: Boolean get() = this == AR
}

@Serializable
enum class ExperienceMode(val label: String, val description: String) {
    SIMPLE("Simple", "Home, Chat, Quiz & Privacy only"),
    STANDARD("Standard", "Balanced daily widgets & tools"),
    UNIVERSE("Universe", "All games, pet, planner & wrapped")
}

@Serializable
enum class ConnectionMode(val label: String) {
    TOGETHER("Together Mode"),
    LONG_DISTANCE("Long-Distance Mode")
}

@Serializable
enum class ThemePreset(val id: String, val label: String, val swatchHex: Long) {
    ROMANTIC_CREAM("romantic_cream", "Romantic Cream", 0xFFFCF8F7),
    BURGUNDY("burgundy", "Royal Burgundy", 0xFF7A1C3D),
    MIDNIGHT("midnight", "Midnight Stars", 0xFF120D14),
    SOFT_LAVENDER("soft_lavender", "Soft Lavender", 0xFFF5F0FA),
    OCEAN_BLUE("ocean_blue", "Mediterranean", 0xFFEEF5FA),
    FOREST_GREEN("forest_green", "Atlas Cedar", 0xFFEEF5F0),
    RAMADAN("ramadan", "Warm Lantern", 0xFFFAF3E6)
}

@Serializable
enum class FontPreset(val label: String) {
    CLASSIC_FRAUNCES("Classic Serif"),
    PLAYFAIR_ROMANTIC("Playfair Editorial"),
    MODERN_SANS("Plus Jakarta Sans"),
    CAIRO_ARABIC("Cairo Multilingual"),
    MONO_TYPE("JetBrains Mono")
}

enum class MainHub(val routeKey: String) {
    HOME("home"),
    CHAT("chat"),
    PLAY("play"),
    LIFE("life"),
    PLANNER("planner"),
    PROFILE("profile")
}

@Serializable
data class ConsentSettings(
    val gpsDistance: Boolean = false,
    val gpsMap: Boolean = false,
    val gpsPrecision: String = "approximate", // "approximate" | "precise"
    val moodVisibility: Boolean = true,
    val availabilityVisibility: Boolean = true,
    val readReceipts: Boolean = true,
    val cycleNextPeriod: Boolean = false,
    val cyclePhase: Boolean = false,
    val cycleWellness: Boolean = false,
    val cycleSymptoms: Boolean = false,
    val cycleSupport: Boolean = false,
    val aiAssistant: Boolean = false,
    val emergencyCardVisible: Boolean = false,
    val notificationsSensitivePreview: Boolean = false,
    val batteryVisibility: Boolean = false,
    val weatherVisibility: Boolean = false,
    val consentVersion: Int = 1,
    val updatedAt: String = ""
)

@Serializable
data class SensitiveAccessLogEntry(
    val id: Long,
    val actorUsername: PartnerUsername,
    val targetUsername: PartnerUsername,
    val category: String,
    val action: String,
    val detail: String,
    val createdAt: String
)

@Serializable
data class CountdownItem(
    val id: Long,
    val title: String,
    val targetIso: String,
    val category: String = "custom",
    val emoji: String = "✨",
    val createdBy: PartnerUsername = PartnerUsername.IDRISS
)

@Serializable
data class WorkspaceConfig(
    val coupleNickname: String = "Idriss & Imane",
    val relationshipStartDate: String? = null,
    val firstMeetingDate: String? = null,
    val nextMeetingDate: String? = null,
    val anniversaryDate: String? = null,
    val couplePhotoUri: String? = null,
    val perUserMode: Map<PartnerUsername, ExperienceMode> = mapOf(
        PartnerUsername.IDRISS to ExperienceMode.UNIVERSE,
        PartnerUsername.IMANE to ExperienceMode.UNIVERSE
    ),
    val perUserConnectionMode: Map<PartnerUsername, ConnectionMode> = mapOf(
        PartnerUsername.IDRISS to ConnectionMode.TOGETHER,
        PartnerUsername.IMANE to ConnectionMode.TOGETHER
    ),
    val perUserThemePreset: Map<PartnerUsername, ThemePreset> = mapOf(
        PartnerUsername.IDRISS to ThemePreset.ROMANTIC_CREAM,
        PartnerUsername.IMANE to ThemePreset.ROMANTIC_CREAM
    ),
    val perUserFontPreset: Map<PartnerUsername, FontPreset> = mapOf(
        PartnerUsername.IDRISS to FontPreset.CLASSIC_FRAUNCES,
        PartnerUsername.IMANE to FontPreset.CLASSIC_FRAUNCES
    ),
    val perUserDarkTheme: Map<PartnerUsername, Boolean> = mapOf(
        PartnerUsername.IDRISS to false,
        PartnerUsername.IMANE to false
    ),
    val perUserTimezone: Map<PartnerUsername, String> = mapOf(
        PartnerUsername.IDRISS to "Africa/Casablanca",
        PartnerUsername.IMANE to "Africa/Casablanca"
    ),
    val perUserLanguage: Map<PartnerUsername, LanguageCode> = mapOf(
        PartnerUsername.IDRISS to LanguageCode.EN,
        PartnerUsername.IMANE to LanguageCode.EN
    ),
    val perUserVaultPin: Map<PartnerUsername, String?> = mapOf(
        PartnerUsername.IDRISS to null,
        PartnerUsername.IMANE to null
    ),
    val ramadanMode: Map<PartnerUsername, Boolean> = mapOf(
        PartnerUsername.IDRISS to false,
        PartnerUsername.IMANE to false
    ),
    val quietHoursEnabled: Map<PartnerUsername, Boolean> = mapOf(
        PartnerUsername.IDRISS to false,
        PartnerUsername.IMANE to false
    ),
    val reducedMotion: Boolean = false,
    val fontScale: Float = 1.0f,
    val soundEffectsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val appLockPin: String? = null,
    val biometricLockEnabled: Boolean = false,
    val screenCaptureRestricted: Boolean = false,
    val chatWallpaperId: String = "cream",
    val hiddenDashboardModules: Set<String> = emptySet(),
    val dashboardOrder: List<String> = listOf(
        "clocks",
        "quick_bar",
        "wake_studio",
        "mood_affection",
        "live_widget",
        "journey",
        "distance_checkin"
    ),
    val partnerPhoneNumbers: Map<PartnerUsername, String> = emptyMap(),
    val countdowns: List<CountdownItem> = emptyList(),
    val coins: Int = 50,
    val xp: Int = 0,
    val affectionXpToday: Map<PartnerUsername, Pair<String, Int>> = emptyMap(),
    val periodRemindersEnabled: Boolean = false,
    val scheduledRemindersEnabled: Boolean = true,
    val twoFactorEnabled: Boolean = false,
    val recoveryCodes: List<String> = emptyList(),
    val deviceSessions: List<DeviceSessionRecord> = emptyList()
)

@Serializable
data class DeviceSessionRecord(
    val sessionId: String,
    val deviceName: String,
    val lastSeenAt: String,
    val current: Boolean = false
)

@Serializable
data class PartnerWeatherSnapshot(
    val username: PartnerUsername,
    val temperatureC: Double,
    val conditionLabel: String,
    val emoji: String,
    val windKmh: Double,
    val fetchedAt: String
)

@Serializable
data class ActiveCallSignal(
    val caller: PartnerUsername,
    val callee: PartnerUsername,
    val kind: String = "audio", // audio | video
    val startedAtEpochMs: Long,
    val status: String = "ringing" // ringing | active
)

@Serializable
data class StrokePoint(
    val x: Float,
    val y: Float,
    val colorHex: Long,
    val size: Float,
    val isNewStroke: Boolean
)

@Serializable
data class WidgetRevision(
    val revision: Int,
    val title: String,
    val widgetType: String,
    val backgroundId: String,
    val textContent: String,
    val stickers: List<String>,
    val strokes: List<StrokePoint>,
    val updatedBy: PartnerUsername,
    val updatedAt: String
)

@Serializable
data class WidgetReaction(
    val username: PartnerUsername,
    val emoji: String,
    val createdAt: String
)

@Serializable
data class WidgetReply(
    val id: Long,
    val username: PartnerUsername,
    val text: String,
    val createdAt: String
)

@Serializable
data class PartnerWidget(
    val id: String,
    val senderUsername: PartnerUsername,
    val recipientUsername: PartnerUsername,
    val title: String,
    val widgetType: String = "love_message",
    val backgroundId: String = "burgundy",
    val textContent: String = "",
    val stickers: List<String> = emptyList(),
    val strokes: List<StrokePoint> = emptyList(),
    val secretHiddenText: String = "",
    val plantGrowth: Int = 25,
    val heartJarCount: Int = 3,
    val mutedByRecipient: Boolean = false,
    val reactions: List<WidgetReaction> = emptyList(),
    val replies: List<WidgetReply> = emptyList(),
    val revision: Int = 1,
    val revisions: List<WidgetRevision> = emptyList(),
    val updatedAt: String = ""
)

@Serializable
data class ChatPollOption(
    val id: String,
    val label: String,
    val votes: List<PartnerUsername> = emptyList()
)

@Serializable
data class ChatPoll(
    val question: String,
    val options: List<ChatPollOption>
)

@Serializable
data class MessageReaction(
    val username: PartnerUsername,
    val emoji: String
)

@Serializable
data class ChatMessage(
    val id: Long,
    val clientMessageId: String = "",
    val senderUsername: PartnerUsername,
    val kind: String = "text", // text, voice, image, sticker, poll, affection, checkin
    val body: String,
    val mediaUri: String? = null,
    val durationSec: Int? = null,
    val poll: ChatPoll? = null,
    val replyToId: Long? = null,
    val reactions: List<MessageReaction> = emptyList(),
    val pinned: Boolean = false,
    val bookmarkedBy: List<PartnerUsername> = emptyList(),
    val editedAt: String? = null,
    val editHistory: List<String> = emptyList(),
    val deletedForUsers: List<PartnerUsername> = emptyList(),
    val deletedForEveryone: Boolean = false,
    val scheduledFor: String? = null,
    val viewOnce: Boolean = false,
    val viewedByRecipient: Boolean = false,
    val expiresAtEpochMs: Long? = null,
    val translatedText: String? = null,
    val readByRecipientAt: String? = null,
    val createdAt: String
)

@Serializable
data class PartnerPresenceState(
    val username: PartnerUsername,
    val moods: List<String> = listOf("happy"),
    val intensity: Int = 3,
    val note: String = "",
    val supportNeed: String = "all_good",
    val weather: String = "sunny",
    val availability: String = "free",
    val availabilityNote: String = "",
    val updatedAt: String = ""
)

@Serializable
data class AffectionEvent(
    val id: Long,
    val senderUsername: PartnerUsername,
    val recipientUsername: PartnerUsername,
    val gestureId: String,
    val label: String,
    val emoji: String,
    val createdAt: String
)

@Serializable
data class StoredLocationRecord(
    val username: PartnerUsername,
    val lat: Double,
    val lng: Double,
    val accuracyMeters: Double,
    val cityLabel: String? = null,
    val updatedAt: String
)

@Serializable
data class SafeCheckIn(
    val id: Long,
    val username: PartnerUsername,
    val status: String,
    val label: String,
    val note: String = "",
    val createdAt: String
)

@Serializable
data class CyclePeriodLog(
    val id: Long,
    val startDate: String,
    val endDate: String? = null,
    val flow: String = "medium",
    val notes: String = "",
    val createdAt: String = ""
)

@Serializable
data class CycleWellnessLog(
    val id: Long,
    val dateKey: String,
    val painLevel: Int = 1,
    val energyLevel: Int = 3,
    val sleepHours: Double = 7.5,
    val waterGlasses: Int = 6,
    val symptoms: List<String> = emptyList(),
    val supportRequest: String = "",
    val privateNote: String = "",
    val createdAt: String = ""
)

// ==================== QUIZ & DISCOVERY ====================

@Serializable
data class ChapterMeta(
    val chapterNumber: Int,
    val slug: String,
    val titleEn: String,
    val titleFr: String,
    val titleDarija: String,
    val subtitleEn: String,
    val subtitleFr: String,
    val subtitleDarija: String,
    val descriptionEn: String,
    val descriptionFr: String,
    val descriptionDarija: String,
    val themeAccent: String = "burgundy",
    val iconName: String = "Sparkles"
)

@Serializable
data class LocalizedOption(
    val value: String,
    val en: String,
    val fr: String,
    val darija: String,
    val emoji: String? = null
)

@Serializable
data class LocalizedLabel(
    val en: String,
    val fr: String,
    val darija: String
)

@Serializable
data class QuestionOptionsConfig(
    val choices: List<LocalizedOption>? = null,
    val minLabel: LocalizedLabel? = null,
    val maxLabel: LocalizedLabel? = null,
    val blankPrefix: LocalizedLabel? = null,
    val blankSuffix: LocalizedLabel? = null,
    val hasPrediction: Boolean? = null
)

@Serializable
data class QuestionSeed(
    val chapterNumber: Int,
    val orderIndex: Int,
    val format: String,
    val promptEn: String,
    val promptFr: String,
    val promptDarija: String,
    val optionsJson: QuestionOptionsConfig? = null,
    val dimension: String,
    val isRequired: Boolean = true,
    val allowSkip: Boolean = true
) {
    val stableId: Int get() = chapterNumber * 1000 + orderIndex
}

@Serializable
data class AnswerPayload(
    val singleValue: String? = null,
    val numberValue: Int? = null,
    val listValue: List<String>? = null,
    val textValue: String? = null
)

@Serializable
data class StoredAnswer(
    val questionId: Int,
    val chapterNumber: Int,
    val username: PartnerUsername,
    val answer: AnswerPayload,
    val isSkipped: Boolean = false
)

@Serializable
data class StoredPrediction(
    val questionId: Int,
    val chapterNumber: Int,
    val predictorUsername: PartnerUsername,
    val predicted: AnswerPayload
)

@Serializable
data class ChapterProgress(
    val chapterNumber: Int,
    val isUnlocked: Boolean = false,
    val idrissCompleted: Boolean = false,
    val imaneCompleted: Boolean = false,
    val resultsUnlocked: Boolean = false,
    val celebratedBy: List<PartnerUsername> = emptyList()
)

@Serializable
data class DailyQuestionSeed(
    val promptEn: String,
    val promptFr: String,
    val promptDarija: String,
    val category: String
)

@Serializable
data class SurpriseChallengeSeed(
    val challengeKey: String,
    val titleEn: String,
    val titleFr: String,
    val titleDarija: String,
    val promptEn: String,
    val promptFr: String,
    val promptDarija: String,
    val category: String
)

@Serializable
data class AchievementSeed(
    val key: String,
    val titleEn: String,
    val titleFr: String,
    val titleDarija: String,
    val descriptionEn: String,
    val descriptionFr: String,
    val descriptionDarija: String,
    val iconName: String
)

@Serializable
data class DateIdea(
    val id: String,
    val vibe: String,
    val setting: String,
    val title: Map<String, String>,
    val description: Map<String, String>,
    val estimatedCost: Map<String, String>,
    val duration: String
)

@Serializable
data class MoroccoCitySeed(
    val slug: String,
    val name: String,
    val emoji: String,
    val region: String,
    val lat: Double,
    val lng: Double,
    val highlightEn: String,
    val highlightDarija: String
)

@Serializable
data class MoroccoDishSeed(
    val id: String,
    val name: String,
    val emoji: String,
    val regionNote: String
)

@Serializable
data class Question36Item(
    val set: Int,
    val number: Int,
    val en: String,
    val fr: String,
    val darija: String
)

@Serializable
data class SwipeCardItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val emoji: String
)

@Serializable
data class ExtrasBundle(
    val dailyQuestions: List<DailyQuestionSeed>,
    val challenges: List<SurpriseChallengeSeed>,
    val achievements: List<AchievementSeed>,
    val dateIdeas: List<DateIdea>,
    val moroccoCities: List<MoroccoCitySeed>,
    val moroccoDishes: List<MoroccoDishSeed>,
    val the36Questions: List<Question36Item>,
    val swipeDecks: Map<String, List<SwipeCardItem>>
)

// ==================== OUR LIFE, PLAY & PLANNER ====================

@Serializable
data class JournalEntry(
    val id: Long,
    val authorUsername: PartnerUsername,
    val category: String = "private",
    val visibility: String = "private", // private | shared_now | scheduled
    val unlockDate: String? = null,
    val title: String,
    val body: String,
    val moodTag: String = "warm",
    val tags: List<String> = emptyList(),
    val isOneSentenceDaily: Boolean = false,
    val deleted: Boolean = false,
    val reactions: List<MessageReaction> = emptyList(),
    val createdAt: String
)

@Serializable
data class SecretLetter(
    val id: Long,
    val senderUsername: PartnerUsername,
    val title: String,
    val body: String,
    val unlockDate: String? = null,
    val openedByRecipient: Boolean = false,
    val createdAt: String
)

@Serializable
data class MemoryItem(
    val id: Long,
    val authorUsername: PartnerUsername,
    val title: String,
    val caption: String,
    val dateKey: String,
    val locationLabel: String = "",
    val imageUri: String? = null,
    val reactions: List<MessageReaction> = emptyList(),
    val createdAt: String
)

@Serializable
data class VaultDocument(
    val id: Long,
    val ownerUsername: PartnerUsername,
    val visibility: String = "private", // private | shared
    val docType: String = "passport",
    val title: String,
    val referenceNumber: String = "",
    val expiryDate: String = "",
    val notes: String = "",
    val createdAt: String
)

@Serializable
data class AppreciationNote(
    val id: Long,
    val authorUsername: PartnerUsername,
    val text: String,
    val createdAt: String
)

@Serializable
data class LoveCoupon(
    val id: Long,
    val creatorUsername: PartnerUsername,
    val title: String,
    val description: String,
    val emoji: String = "🎟️",
    val redeemedBy: PartnerUsername? = null,
    val redeemedAt: String? = null,
    val createdAt: String
)

@Serializable
data class InsideJokeEntry(
    val id: Long,
    val term: String,
    val meaning: String,
    val originStory: String = "",
    val languageTag: String = "darija",
    val addedBy: PartnerUsername,
    val createdAt: String
)

@Serializable
data class PhotoRitualSubmission(
    val imageUri: String,
    val caption: String,
    val submittedAt: String
)

@Serializable
data class PhotoRitualItem(
    val id: Long,
    val dateKey: String,
    val prompt: String,
    val submissions: Map<PartnerUsername, PhotoRitualSubmission> = emptyMap()
)

@Serializable
data class TimeCapsuleItem(
    val id: Long,
    val authorUsername: PartnerUsername,
    val title: String,
    val body: String,
    val unlockDate: String,
    val kind: String = "open_when", // time_capsule | future_prediction | open_when
    val openWhenTag: String = "",
    val openedByRecipient: Boolean = false,
    val createdAt: String
)

@Serializable
data class EncyclopediaEntry(
    val id: Long,
    val ownerUsername: PartnerUsername,
    val section: String,
    val key: String,
    val value: String,
    val updatedAt: String
)

@Serializable
data class MultiplayerGameSession(
    val id: Long,
    val gameType: String,
    val status: String = "active", // active | finished
    val createdBy: PartnerUsername,
    val turn: PartnerUsername,
    val winner: String? = null, // "idriss" | "imane" | "draw" | null
    val movesCount: Int = 0,
    val stateMap: Map<String, String> = emptyMap(),
    val createdAt: String,
    val updatedAt: String
)

@Serializable
data class CourtCase(
    val id: Long,
    val filedBy: PartnerUsername,
    val accused: PartnerUsername,
    val title: String,
    val charge: String,
    val evidenceIdriss: String = "",
    val evidenceImane: String = "",
    val votes: Map<PartnerUsername, String> = emptyMap(),
    val verdict: String? = null,
    val createdAt: String
)

@Serializable
data class PetDiaryEntry(
    val id: Long,
    val actor: PartnerUsername,
    val action: String,
    val timestamp: String
)

@Serializable
data class VirtualPetState(
    val adopted: Boolean = false,
    val species: String = "fennec",
    val name: String = "Mochi",
    val accessory: String = "none",
    val happiness: Int = 80,
    val energy: Int = 80,
    val fullness: Int = 80,
    val level: Int = 1,
    val xp: Int = 0,
    val lastInteractionBy: PartnerUsername? = null,
    val lastActionLabel: String = "Ready to adopt",
    val diary: List<PetDiaryEntry> = emptyList()
)

@Serializable
data class PlacedHomeItem(
    val id: String,
    val room: String,
    val item: String,
    val emoji: String
)

@Serializable
data class GardenPlant(
    val id: Long,
    val name: String,
    val species: String,
    val growthPct: Int = 20,
    val wateredBy: PartnerUsername,
    val wateredAt: String
)

@Serializable
data class DreamHomeProposal(
    val location: String,
    val style: String,
    val mustHave: String,
    val budgetNote: String = ""
)

@Serializable
data class VirtualHomeState(
    val activeRoom: String = "living_room",
    val lightingMood: String = "warm_lantern",
    val placedItems: List<PlacedHomeItem> = emptyList(),
    val gardenPlants: List<GardenPlant> = listOf(
        GardenPlant(1, "Olive Sapling", "olive_tree", 30, PartnerUsername.IDRISS, "Today")
    ),
    val dreamHomeProposals: Map<PartnerUsername, DreamHomeProposal> = emptyMap()
)

@Serializable
data class CalendarEventItem(
    val id: Long,
    val ownerUsername: PartnerUsername,
    val title: String,
    val dateKey: String,
    val timeStr: String,
    val category: String = "date",
    val privacy: String = "shared", // shared | busy_only | private
    val createdAt: String
)

@Serializable
data class SharedTaskItem(
    val id: Long,
    val creatorUsername: PartnerUsername,
    val title: String,
    val listType: String = "task", // task | grocery | packing
    val completed: Boolean = false,
    val createdAt: String
)

@Serializable
data class SharedNoteItem(
    val id: Long,
    val authorUsername: PartnerUsername,
    val title: String,
    val content: String,
    val pinned: Boolean = false,
    val updatedAt: String
)

@Serializable
data class ExpenseItem(
    val id: Long,
    val paidBy: PartnerUsername,
    val title: String,
    val amount: Double,
    val currency: String = "MAD",
    val category: String = "date",
    val splitType: String = "shared_50_50",
    val dateKey: String,
    val createdAt: String
)

@Serializable
data class WishlistGiftItem(
    val id: Long,
    val ownerUsername: PartnerUsername,
    val targetFor: PartnerUsername,
    val isSecretSurprise: Boolean = false,
    val title: String,
    val estimatedPrice: String = "",
    val notes: String = "",
    val purchased: Boolean = false,
    val createdAt: String
)

@Serializable
data class BucketListItem(
    val id: Long,
    val addedBy: PartnerUsername,
    val title: String,
    val category: String = "travel",
    val completed: Boolean = false,
    val createdAt: String
)

@Serializable
data class WatchMediaItem(
    val id: Long,
    val addedBy: PartnerUsername,
    val title: String,
    val kind: String = "movie",
    val status: String = "watchlist",
    val progressLabel: String = "",
    val createdAt: String
)

@Serializable
data class RadioTrackItem(
    val id: Long,
    val addedBy: PartnerUsername,
    val title: String,
    val artist: String,
    val dedicationNote: String = "",
    val createdAt: String
)

@Serializable
data class RecipeItem(
    val id: Long,
    val addedBy: PartnerUsername,
    val title: String,
    val ingredients: List<String>,
    val instructions: String,
    val createdAt: String
)

@Serializable
data class TravelPlanItem(
    val id: Long,
    val createdBy: PartnerUsername,
    val destination: String,
    val startDate: String,
    val endDate: String,
    val estimatedBudgetMad: Double = 0.0,
    val notes: String = "",
    val createdAt: String
)

@Serializable
data class LoveMapPlace(
    val id: Long,
    val addedBy: PartnerUsername,
    val title: String,
    val city: String,
    val lat: Double,
    val lng: Double,
    val visitedDate: String,
    val memoryNote: String
)

@Serializable
data class HabitLogItem(
    val id: Long,
    val ownerUsername: PartnerUsername,
    val dateKey: String,
    val waterGlasses: Int,
    val sleepHours: Double,
    val walkMinutes: Int,
    val note: String = ""
)

@Serializable
data class EmergencyCardData(
    val ownerUsername: PartnerUsername,
    val bloodType: String = "",
    val allergies: String = "",
    val medications: String = "",
    val emergencyContact: String = "",
    val importantNotes: String = "",
    val updatedAt: String = ""
)

@Serializable
data class SupportReflectionItem(
    val id: Long,
    val authorUsername: PartnerUsername,
    val kind: String = "weekly_reflection",
    val title: String,
    val body: String,
    val acknowledgedByPartner: Boolean = false,
    val createdAt: String
)

@Serializable
data class SharedLinkItem(
    val id: Long,
    val addedBy: PartnerUsername,
    val title: String,
    val url: String,
    val category: String = "reel",
    val createdAt: String
)

@Serializable
data class ConnectionSignalsState(
    val thinkingOfYouCount: Map<PartnerUsername, Int> = mapOf(
        PartnerUsername.IDRISS to 0,
        PartnerUsername.IMANE to 0
    ),
    val lastTouchAt: Map<PartnerUsername, String?> = emptyMap(),
    val focusActive: Boolean = false,
    val focusStartedBy: PartnerUsername? = null,
    val focusLabel: String = "Quiet Co-Study",
    val moroccoVisitedCities: List<String> = emptyList(),
    val moroccoTriedDishes: List<String> = emptyList(),
    val sharedLinks: List<SharedLinkItem> = emptyList()
)

@Serializable
data class WakeAlarmEvent(
    val id: Long,
    val senderUsername: PartnerUsername,
    val targetUsername: PartnerUsername,
    val eventType: String = "wake_request", // wake_request | emergency_alarm
    val targetTime: String = "07:30",
    val ringToneLabel: String = "Warm Sunrise",
    val note: String = "",
    val status: String = "pending", // pending | snoozed | acknowledged | dismissed
    val snoozeCount: Int = 0,
    val createdAt: String,
    val acknowledgedAt: String? = null
)

@Serializable
data class WakeStreakStats(
    val idrissStreak: Int = 0,
    val idrissBest: Int = 0,
    val idrissLastDateKey: String? = null,
    val imaneStreak: Int = 0,
    val imaneBest: Int = 0,
    val imaneLastDateKey: String? = null,
    val mutualStreak: Int = 0,
    val mutualBest: Int = 0,
    val lastMutualDateKey: String? = null,
    val historyLog: List<String> = emptyList()
)

@Serializable
data class CallHistoryEntry(
    val id: Long,
    val caller: PartnerUsername,
    val callee: PartnerUsername,
    val kind: String = "audio", // audio | video
    val durationSec: Int = 0,
    val status: String = "completed", // completed | missed | declined
    val createdAt: String
)

@Serializable
data class SubscriptionItem(
    val id: Long,
    val ownerUsername: PartnerUsername,
    val name: String,
    val amountMad: Double,
    val billingCycle: String = "Monthly",
    val renewalDate: String = "",
    val paidBy: PartnerUsername = PartnerUsername.IDRISS
)

@Serializable
data class SavingsGoalItem(
    val id: Long,
    val title: String,
    val targetMad: Double,
    val savedMad: Double = 0.0,
    val emoji: String = "✨"
)

@Serializable
data class DecisionItem(
    val id: Long,
    val title: String,
    val pros: List<String> = emptyList(),
    val cons: List<String> = emptyList(),
    val votes: Map<PartnerUsername, String> = emptyMap(),
    val createdAt: String
)

@Serializable
data class RamadanGoalItem(
    val id: Long,
    val ownerUsername: PartnerUsername,
    val title: String,
    val completed: Boolean = false
)

@Serializable
data class NotificationLogEntry(
    val id: Long,
    val category: String,
    val title: String,
    val body: String,
    val createdAt: String
)

@Serializable
data class MealPlanEntry(
    val dayOfWeek: String,
    val mealName: String,
    val note: String = "",
    val updatedBy: PartnerUsername = PartnerUsername.IDRISS
)

@Serializable
data class AgreementItem(
    val id: Long,
    val title: String,
    val promiseText: String,
    val versionHistory: List<String> = emptyList(),
    val updatedBy: PartnerUsername,
    val updatedAt: String
)

@Serializable
data class UniverseState(
    val activeViewer: PartnerUsername = PartnerUsername.IDRISS,
    val workspace: WorkspaceConfig = WorkspaceConfig(),
    val consents: Map<PartnerUsername, ConsentSettings> = mapOf(
        PartnerUsername.IDRISS to ConsentSettings(),
        PartnerUsername.IMANE to ConsentSettings()
    ),
    val accessLogs: List<SensitiveAccessLogEntry> = emptyList(),
    val widgets: Map<PartnerUsername, PartnerWidget> = mapOf(
        PartnerUsername.IDRISS to PartnerWidget(
            id = "widget_idriss_to_imane",
            senderUsername = PartnerUsername.IDRISS,
            recipientUsername = PartnerUsername.IMANE,
            title = "Thinking of you",
            widgetType = "love_message",
            backgroundId = "burgundy",
            textContent = "Mint tea & warm thoughts from me to you.",
            stickers = listOf("🫖", "✨"),
            updatedAt = "Today"
        ),
        PartnerUsername.IMANE to PartnerWidget(
            id = "widget_imane_to_idriss",
            senderUsername = PartnerUsername.IMANE,
            recipientUsername = PartnerUsername.IDRISS,
            title = "Cozy reminder",
            widgetType = "love_message",
            backgroundId = "plum",
            textContent = "Hope your day feels calm and bright!",
            stickers = listOf("🌙", "🫶"),
            updatedAt = "Today"
        )
    ),
    val presence: Map<PartnerUsername, PartnerPresenceState> = mapOf(
        PartnerUsername.IDRISS to PartnerPresenceState(username = PartnerUsername.IDRISS),
        PartnerUsername.IMANE to PartnerPresenceState(username = PartnerUsername.IMANE)
    ),
    val affectionEvents: List<AffectionEvent> = emptyList(),
    val locations: Map<PartnerUsername, StoredLocationRecord?> = emptyMap(),
    val checkIns: List<SafeCheckIn> = emptyList(),
    val messages: List<ChatMessage> = emptyList(),
    val cyclePeriods: List<CyclePeriodLog> = emptyList(),
    val cycleWellness: List<CycleWellnessLog> = emptyList(),
    val chapterProgress: Map<Int, ChapterProgress> = mapOf(
        1 to ChapterProgress(chapterNumber = 1, isUnlocked = true)
    ),
    val quizAnswers: List<StoredAnswer> = emptyList(),
    val quizPredictions: List<StoredPrediction> = emptyList(),
    val dailyAnswers: Map<String, Map<PartnerUsername, String>> = emptyMap(),
    val completedChallenges: Map<String, List<PartnerUsername>> = emptyMap(),
    val journals: List<JournalEntry> = emptyList(),
    val letters: List<SecretLetter> = emptyList(),
    val memories: List<MemoryItem> = emptyList(),
    val vaultDocuments: List<VaultDocument> = emptyList(),
    val appreciationJar: List<AppreciationNote> = emptyList(),
    val loveCoupons: List<LoveCoupon> = emptyList(),
    val insideJokes: List<InsideJokeEntry> = emptyList(),
    val photoRituals: List<PhotoRitualItem> = emptyList(),
    val capsules: List<TimeCapsuleItem> = emptyList(),
    val encyclopedia: List<EncyclopediaEntry> = emptyList(),
    val games: List<MultiplayerGameSession> = emptyList(),
    val courtCases: List<CourtCase> = emptyList(),
    val pet: VirtualPetState = VirtualPetState(),
    val virtualHome: VirtualHomeState = VirtualHomeState(),
    val swipeVotes: Map<String, Map<PartnerUsername, Map<String, String>>> = emptyMap(),
    val calendar: List<CalendarEventItem> = emptyList(),
    val tasks: List<SharedTaskItem> = emptyList(),
    val notes: List<SharedNoteItem> = emptyList(),
    val expenses: List<ExpenseItem> = emptyList(),
    val wishlist: List<WishlistGiftItem> = emptyList(),
    val bucketList: List<BucketListItem> = emptyList(),
    val watchMedia: List<WatchMediaItem> = emptyList(),
    val radioTracks: List<RadioTrackItem> = emptyList(),
    val recipes: List<RecipeItem> = emptyList(),
    val travelPlans: List<TravelPlanItem> = emptyList(),
    val loveMapPlaces: List<LoveMapPlace> = emptyList(),
    val habits: List<HabitLogItem> = emptyList(),
    val emergencyCards: Map<PartnerUsername, EmergencyCardData> = emptyMap(),
    val supportReflections: List<SupportReflectionItem> = emptyList(),
    val connection: ConnectionSignalsState = ConnectionSignalsState(),
    val wakeAlarms: List<WakeAlarmEvent> = emptyList(),
    val wakeStreaks: WakeStreakStats = WakeStreakStats(),
    val callHistory: List<CallHistoryEntry> = emptyList(),
    val subscriptions: List<SubscriptionItem> = emptyList(),
    val savingsGoals: List<SavingsGoalItem> = emptyList(),
    val decisions: List<DecisionItem> = emptyList(),
    val ramadanGoals: List<RamadanGoalItem> = emptyList(),
    val notificationLogs: List<NotificationLogEntry> = emptyList(),
    val mealPlans: Map<String, MealPlanEntry> = emptyMap(),
    val agreements: List<AgreementItem> = emptyList(),
    val batteryLevels: Map<PartnerUsername, Int> = emptyMap(),
    val weatherSnapshots: Map<PartnerUsername, PartnerWeatherSnapshot> = emptyMap(),
    val activeCall: ActiveCallSignal? = null,
    // Private couple feed & stories (no public audience)
    val feedPosts: List<FeedPost> = emptyList(),
    val stories: List<Story> = emptyList(),
    val storyHighlights: List<StoryHighlight> = emptyList(),
    val feedLastSeen: Map<PartnerUsername, String> = emptyMap(),
    val nextId: Long = 100L
)

// ==================== PRIVATE FEED & STORIES ====================

@Serializable
data class FeedComment(
    val id: Long,
    val author: PartnerUsername,
    val text: String,
    /** Set when this comment replies to another comment. */
    val parentId: Long? = null,
    val createdAt: String
)

@Serializable
data class FeedPollOption(
    val text: String,
    val voters: List<PartnerUsername> = emptyList()
)

@Serializable
data class FeedPost(
    val id: Long,
    val author: PartnerUsername,
    /** text | photo | poll | question | quote | life_update */
    val kind: String = "text",
    val text: String = "",
    val mediaUris: List<String> = emptyList(),
    val hashtags: List<String> = emptyList(),
    val mentions: List<PartnerUsername> = emptyList(),
    val pollOptions: List<FeedPollOption> = emptyList(),
    val comments: List<FeedComment> = emptyList(),
    val reactions: List<MessageReaction> = emptyList(),
    val pinned: Boolean = false,
    val savedBy: List<PartnerUsername> = emptyList(),
    val archived: Boolean = false,
    /** Drafts are only ever shown to their author. */
    val isDraft: Boolean = false,
    /** Scheduled publish instant (ISO-8601); hidden from the partner until then. */
    val publishAt: String? = null,
    val createdAt: String,
    val editedAt: String? = null
)

@Serializable
data class Story(
    val id: Long,
    val author: PartnerUsername,
    /** text | photo */
    val kind: String = "text",
    val text: String = "",
    val mediaUri: String? = null,
    val backgroundArgb: Long = 0xFF7A1F3D,
    val createdAt: String,
    val expiresAt: String,
    val seenBy: List<PartnerUsername> = emptyList(),
    val reactions: List<MessageReaction> = emptyList(),
    val replies: List<FeedComment> = emptyList()
)

@Serializable
data class StoryHighlight(
    val id: Long,
    val owner: PartnerUsername,
    val title: String,
    /** Copies, so highlights survive after the original stories expire. */
    val stories: List<Story> = emptyList(),
    val createdAt: String
)
