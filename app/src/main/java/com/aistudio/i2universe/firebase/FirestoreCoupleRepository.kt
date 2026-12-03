package com.aistudio.i2universe.firebase

import android.content.Context
import com.aistudio.i2universe.R
import com.aistudio.i2universe.domain.PartnerUsername
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

class FirestoreCoupleRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth
    private val idPattern = Regex("^[a-zA-Z0-9_\\-]+$")

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to sync.")

    private fun validateId(id: String) {
        require(id.isNotBlank() && id.length <= 128 && idPattern.matches(id)) {
            "Invalid document identifier."
        }
    }

    private fun generateInviteCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val rng = SecureRandom()
        return buildString(8) {
            append("I2")
            repeat(6) { append(alphabet[rng.nextInt(alphabet.length)]) }
        }
    }

    fun observeUserAccount(uid: String): Flow<UserAccountDoc?> = flow {
        require(uid.isNotBlank()) { "Authenticated UID required." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserAccountDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    unwrapFirestoreFlowError(error, OperationType.GET, path, uid)
                }
        )
    }

    fun observeWorkspaces(uid: String): Flow<List<CoupleWorkspaceDoc>> = flow {
        require(uid.isNotBlank()) { "Authenticated UID required." }
        val path = "workspaces"
        emitAll(
            db.collection("workspaces")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CoupleWorkspaceDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    unwrapFirestoreFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeWakeEvents(uid: String, workspaceId: String): Flow<List<WakeEventDoc>> = flow {
        require(uid.isNotBlank() && workspaceId.isNotBlank()) { "Workspace ID required." }
        validateId(workspaceId)
        val path = "workspaces/$workspaceId/wakeEvents"
        emitAll(
            db.collection("workspaces").document(workspaceId).collection("wakeEvents")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WakeEventDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    unwrapFirestoreFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeLiveMessages(uid: String, workspaceId: String): Flow<List<LiveSyncMessageDoc>> = flow {
        require(uid.isNotBlank() && workspaceId.isNotBlank()) { "Workspace ID required." }
        validateId(workspaceId)
        val path = "workspaces/$workspaceId/liveMessages"
        emitAll(
            db.collection("workspaces").document(workspaceId).collection("liveMessages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LiveSyncMessageDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    unwrapFirestoreFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    private fun unwrapFirestoreFlowError(
        error: Throwable,
        op: OperationType,
        path: String,
        uid: String
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw (firestoreError ?: error)
    }

    suspend fun bootstrapUserAndWorkspace(defaultNickname: String = "Idriss & Imane"): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            requireUserId()
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (userSnap.exists()) {
                val existingWsId = userSnap.getString("workspaceId").orEmpty()
                if (existingWsId.isNotBlank()) return Result.success(existingWsId)
            }

            // Look up existing workspace first before creating a personal couple workspace
            val existingWs = db.collection("workspaces")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
                .documents
                .firstOrNull()

            val wsId = existingWs?.id ?: "ws_${uid.take(24)}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            validateId(wsId)

            if (existingWs == null) {
                val wsDoc = CoupleWorkspaceDoc(
                    ownerId = uid,
                    memberUids = listOf(uid),
                    inviteCode = generateInviteCode(),
                    coupleNickname = defaultNickname.take(80).ifBlank { "Idriss & Imane" },
                    coins = 50L,
                    xp = 0L,
                    syncRevision = 1L
                )
                db.collection("workspaces").document(wsId).set(wsDoc.toCreateMap()).await()
            }

            val currentUser = auth.currentUser
            val userDoc = UserAccountDoc(
                userId = uid,
                displayName = (currentUser?.displayName ?: "Partner").take(80),
                email = currentUser?.email?.take(160),
                partnerRole = "idriss",
                workspaceId = wsId,
                wakeStreakCurrent = 0L,
                wakeStreakBest = 0L,
                aiConsentEnabled = false
            )
            if (!userSnap.exists()) {
                userRef.set(userDoc.toCreateMap()).await()
            } else {
                userRef.update(mapOf("workspaceId" to wsId, "updatedAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(wsId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun joinWorkspaceWithInvite(workspaceId: String, inviteCode: String, existingMembers: List<String>): Result<Unit> {
        val cleanWs = workspaceId.trim()
        val cleanCode = inviteCode.trim().uppercase()
        val path = "workspaces/$cleanWs"
        return try {
            val uid = requireUserId()
            validateId(cleanWs)
            require(cleanCode.length in 4..24) { "Invalid invite code." }
            require(existingMembers.size == 1) { "Workspace already has 2 partners." }
            db.collection("workspaces").document(cleanWs).update(
                mapOf(
                    "memberUids" to (existingMembers + uid),
                    "inviteCode" to cleanCode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "workspaceId" to cleanWs,
                    "partnerRole" to "imane",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncWorkspaceSnapshot(
        workspaceId: String,
        nickname: String,
        coins: Int,
        xp: Int,
        idrissStreak: Int,
        imaneStreak: Int,
        mutualStreak: Int,
        bestMutualStreak: Int,
        lastMutualDate: String?,
        nextRevision: Long,
        payloadJson: String
    ): Result<Unit> {
        val path = "workspaces/$workspaceId"
        return try {
            requireUserId()
            validateId(workspaceId)
            val updates = buildMap<String, Any> {
                put("coupleNickname", nickname.take(80).ifBlank { "Idriss & Imane" })
                put("coins", coins.toLong().coerceIn(0L, 10_000_000L))
                put("xp", xp.toLong().coerceIn(0L, 100_000_000L))
                put("idrissWakeStreak", idrissStreak.toLong().coerceIn(0L, 50_000L))
                put("imaneWakeStreak", imaneStreak.toLong().coerceIn(0L, 50_000L))
                put("mutualWakeStreak", mutualStreak.toLong().coerceIn(0L, 50_000L))
                put("bestMutualWakeStreak", bestMutualStreak.toLong().coerceIn(0L, 50_000L))
                if (!lastMutualDate.isNullOrBlank()) {
                    put("lastMutualWakeDateKey", lastMutualDate.take(20))
                }
                put("syncRevision", nextRevision.coerceAtLeast(1L))
                if (payloadJson.length <= 750_000) {
                    put("snapshotPayload", payloadJson)
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("workspaces").document(workspaceId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserSettings(
        partnerRole: PartnerUsername? = null,
        aiConsentEnabled: Boolean? = null,
        wakeStreakCurrent: Int? = null,
        wakeStreakBest: Int? = null,
        lastWakeDateKey: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            requireUserId()
            val updates = buildMap<String, Any> {
                if (partnerRole != null) put("partnerRole", partnerRole.id)
                if (aiConsentEnabled != null) put("aiConsentEnabled", aiConsentEnabled)
                if (wakeStreakCurrent != null) put("wakeStreakCurrent", wakeStreakCurrent.toLong().coerceIn(0L, 50_000L))
                if (wakeStreakBest != null) put("wakeStreakBest", wakeStreakBest.toLong().coerceIn(0L, 50_000L))
                if (!lastWakeDateKey.isNullOrBlank()) put("lastWakeDateKey", lastWakeDateKey.take(20))
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendWakeEvent(
        workspaceId: String,
        memberUids: List<String>,
        senderPartner: PartnerUsername,
        targetPartner: PartnerUsername,
        eventType: String,
        targetTime: String,
        ringToneLabel: String,
        note: String
    ): Result<String> {
        val docRef = db.collection("workspaces").document(workspaceId).collection("wakeEvents").document()
        val path = docRef.path
        return try {
            val uid = requireUserId()
            validateId(workspaceId)
            validateId(docRef.id)
            val safeMembers = if (uid in memberUids) memberUids.take(2) else listOf(uid)
            val doc = WakeEventDoc(
                workspaceId = workspaceId,
                senderUid = uid,
                memberUids = safeMembers,
                senderPartner = senderPartner.id,
                targetPartner = targetPartner.id,
                eventType = if (eventType == "emergency_alarm") "emergency_alarm" else "wake_request",
                targetTime = targetTime.take(20).ifBlank { "07:30" },
                ringToneLabel = ringToneLabel.take(40),
                note = note.take(300)
            )
            docRef.set(doc.toCreateMap()).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun snoozeOrEscalateWakeEvent(
        workspaceId: String,
        eventId: String,
        newStatus: String,
        snoozeCount: Int,
        eventType: String,
        note: String
    ): Result<Unit> {
        val path = "workspaces/$workspaceId/wakeEvents/$eventId"
        return try {
            requireUserId()
            validateId(workspaceId)
            validateId(eventId)
            require(newStatus in listOf("pending", "snoozed")) { "Invalid status" }
            db.document(path).update(
                mapOf(
                    "status" to newStatus,
                    "snoozeCount" to snoozeCount.toLong().coerceIn(0L, 20L),
                    "eventType" to if (eventType == "emergency_alarm") "emergency_alarm" else "wake_request",
                    "note" to note.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveWakeEvent(
        workspaceId: String,
        eventId: String,
        acknowledge: Boolean
    ): Result<Unit> {
        val path = "workspaces/$workspaceId/wakeEvents/$eventId"
        return try {
            requireUserId()
            validateId(workspaceId)
            validateId(eventId)
            val status = if (acknowledge) "acknowledged" else "dismissed"
            db.document(path).update(
                mapOf(
                    "status" to status,
                    "partnerAcknowledged" to acknowledge,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendLiveMessage(
        workspaceId: String,
        memberUids: List<String>,
        senderPartner: PartnerUsername,
        kind: String,
        body: String
    ): Result<Unit> {
        val docRef = db.collection("workspaces").document(workspaceId).collection("liveMessages").document()
        val path = docRef.path
        return try {
            val uid = requireUserId()
            validateId(workspaceId)
            val safeBody = body.trim().take(2000)
            require(safeBody.isNotBlank()) { "Message body cannot be blank" }
            val safeMembers = if (uid in memberUids) memberUids.take(2) else listOf(uid)
            val doc = LiveSyncMessageDoc(
                workspaceId = workspaceId,
                senderUid = uid,
                memberUids = safeMembers,
                senderPartner = senderPartner.id,
                kind = kind,
                body = safeBody
            )
            docRef.set(doc.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // ==================== SHARED PHOTOS (free tier, no Cloud Storage) ====================

    /**
     * Stores one compressed photo as its own document under the couple workspace.
     * Security rules limit it to the two members and to under 1 MB.
     */
    suspend fun uploadMedia(
        workspaceId: String,
        memberUids: List<String>,
        mediaId: String,
        bytes: ByteArray
    ): Result<Unit> {
        val path = "workspaces/$workspaceId/media/$mediaId"
        return try {
            val uid = requireUserId()
            validateId(workspaceId)
            validateId(mediaId)
            require(bytes.size in 1 until MAX_MEDIA_BYTES) { "Photo is too large to sync." }
            val ref = db.collection("workspaces").document(workspaceId).collection("media").document(mediaId)
            ref.set(
                mapOf(
                    "workspaceId" to workspaceId,
                    "ownerUid" to uid,
                    "memberUids" to memberUids.take(2),
                    "mime" to "image/jpeg",
                    "sizeBytes" to bytes.size.toLong(),
                    "data" to com.google.firebase.firestore.Blob.fromBytes(bytes),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /** Downloads a photo's bytes, or null when it doesn't exist or isn't readable. */
    suspend fun fetchMedia(workspaceId: String, mediaId: String): ByteArray? {
        return try {
            requireUserId()
            validateId(workspaceId)
            validateId(mediaId)
            val snap = db.collection("workspaces").document(workspaceId).collection("media").document(mediaId).get().await()
            snap.getBlob("data")?.toBytes()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    companion object {
        /** Firestore documents are capped at 1 MiB; stay safely below it. */
        const val MAX_MEDIA_BYTES = 950_000
    }
}
