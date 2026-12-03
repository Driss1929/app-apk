package com.aistudio.i2universe.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class UserAccountDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val partnerRole: String = "idriss",
    val workspaceId: String = "",
    val wakeStreakCurrent: Long = 0L,
    val wakeStreakBest: Long = 0L,
    val lastWakeDateKey: String? = null,
    val aiConsentEnabled: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap<String, Any?> {
        put("userId", userId)
        put("displayName", displayName.take(80).ifBlank { "Partner" })
        put("email", email?.take(160)?.takeIf { it.isNotBlank() })
        put("partnerRole", if (partnerRole == "imane") "imane" else "idriss")
        put("workspaceId", workspaceId.take(128))
        put("wakeStreakCurrent", wakeStreakCurrent.coerceIn(0L, 50_000L))
        put("wakeStreakBest", wakeStreakBest.coerceIn(0L, 50_000L))
        put("lastWakeDateKey", lastWakeDateKey?.take(20)?.takeIf { it.isNotBlank() })
        put("aiConsentEnabled", aiConsentEnabled)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }.filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class CoupleWorkspaceDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val inviteCode: String = "",
    val coupleNickname: String = "Idriss & Imane",
    val idrissWakeStreak: Long = 0L,
    val imaneWakeStreak: Long = 0L,
    val mutualWakeStreak: Long = 0L,
    val bestMutualWakeStreak: Long = 0L,
    val lastMutualWakeDateKey: String? = null,
    val coins: Long = 50L,
    val xp: Long = 0L,
    val syncRevision: Long = 1L,
    val snapshotPayload: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap<String, Any?> {
        put("ownerId", ownerId)
        put("memberUids", memberUids.take(2))
        put("inviteCode", inviteCode.take(24))
        put("coupleNickname", coupleNickname.take(80).ifBlank { "Idriss & Imane" })
        put("idrissWakeStreak", idrissWakeStreak.coerceIn(0L, 50_000L))
        put("imaneWakeStreak", imaneWakeStreak.coerceIn(0L, 50_000L))
        put("mutualWakeStreak", mutualWakeStreak.coerceIn(0L, 50_000L))
        put("bestMutualWakeStreak", bestMutualWakeStreak.coerceIn(0L, 50_000L))
        put("lastMutualWakeDateKey", lastMutualWakeDateKey?.take(20)?.takeIf { it.isNotBlank() })
        put("coins", coins.coerceIn(0L, 10_000_000L))
        put("xp", xp.coerceIn(0L, 100_000_000L))
        put("syncRevision", syncRevision.coerceAtLeast(0L))
        put("snapshotPayload", snapshotPayload?.take(750_000)?.takeIf { it.isNotBlank() })
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }.filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class WakeEventDoc(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val senderUid: String = "",
    val memberUids: List<String> = emptyList(),
    val senderPartner: String = "idriss",
    val targetPartner: String = "imane",
    val eventType: String = "wake_request",
    val targetTime: String = "07:30",
    val ringToneLabel: String = "Warm Sunrise",
    val note: String = "",
    val status: String = "pending",
    val snoozeCount: Long = 0L,
    val partnerAcknowledged: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "workspaceId" to workspaceId,
        "senderUid" to senderUid,
        "memberUids" to memberUids.take(2),
        "senderPartner" to if (senderPartner == "imane") "imane" else "idriss",
        "targetPartner" to if (targetPartner == "imane") "imane" else "idriss",
        "eventType" to if (eventType == "emergency_alarm") "emergency_alarm" else "wake_request",
        "targetTime" to targetTime.take(20).ifBlank { "07:30" },
        "ringToneLabel" to ringToneLabel.take(40),
        "note" to note.take(300),
        "status" to "pending",
        "snoozeCount" to 0L,
        "partnerAcknowledged" to false,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class LiveSyncMessageDoc(
    @DocumentId val id: String = "",
    val workspaceId: String = "",
    val senderUid: String = "",
    val memberUids: List<String> = emptyList(),
    val senderPartner: String = "idriss",
    val kind: String = "text",
    val body: String = "",
    val translatedBody: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap<String, Any?> {
        put("workspaceId", workspaceId)
        put("senderUid", senderUid)
        put("memberUids", memberUids.take(2))
        put("senderPartner", if (senderPartner == "imane") "imane" else "idriss")
        put("kind", kind.takeIf { it in listOf("text", "affection", "wake", "checkin") } ?: "text")
        put("body", body.take(2000).ifBlank { "Thinking of you" })
        put("translatedBody", translatedBody?.take(2000)?.takeIf { it.isNotBlank() })
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }.filterValues { it != null }.mapValues { it.value!! }
}
