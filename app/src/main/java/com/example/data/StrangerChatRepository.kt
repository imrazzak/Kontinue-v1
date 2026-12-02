package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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

sealed interface QueueJoinOutcome {
    data object Waiting : QueueJoinOutcome
    data class Matched(
        val roomId: String,
        val memberUids: List<String>,
        val partnerName: String,
        val partnerAge: Int,
        val partnerGender: String
    ) : QueueJoinOutcome
}

class StrangerChatRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing chat.")
        if (expectedUid != null) {
            check(uid == expectedUid) { "Signed-in user changed; refusing cross-user access." }
        }
        return uid
    }

    private fun extractFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    suspend fun findOrJoinQueue(
        userId: String,
        displayName: String,
        age: Int,
        gender: String
    ): Result<QueueJoinOutcome> {
        val cleanName = displayName.trim().take(20)
        val safeAge = if (age in 18..99) age.toLong() else 0L
        val safeGender = if (gender in listOf("m", "f")) gender else ""
        val queueCol = db.collection("chat_queue")

        return try {
            val uid = requireUserId(userId)
            val waitingSnap = queueCol
                .whereEqualTo("status", "waiting")
                .limit(5)
                .get()
                .await()

            val candidate = waitingSnap.documents
                .mapNotNull { doc ->
                    doc.toObject(
                        ChatQueueDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .firstOrNull { it.userId.isNotBlank() && it.userId != uid }

            if (candidate != null) {
                val roomRef = db.collection("chat_rooms").document()
                val members = listOf(candidate.userId, uid)
                roomRef.set(
                    mapOf(
                        "memberUids" to members,
                        "status" to "active",
                        "endedBy" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                queueCol.document(candidate.userId)
                    .update(
                        mapOf(
                            "status" to "matched",
                            "roomId" to roomRef.id,
                            "partnerName" to cleanName,
                            "partnerAge" to safeAge,
                            "partnerGender" to safeGender,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .await()

                // Remove our own stale queue doc if any
                runCatching { queueCol.document(uid).delete().await() }

                Result.success(
                    QueueJoinOutcome.Matched(
                        roomId = roomRef.id,
                        memberUids = members,
                        partnerName = candidate.displayName.ifBlank { "Stranger" },
                        partnerAge = candidate.age.toInt(),
                        partnerGender = candidate.gender
                    )
                )
            } else {
                val ownRef = queueCol.document(uid)
                val existing = ownRef.get().await()
                if (existing.exists()) {
                    ownRef.update(
                        mapOf(
                            "displayName" to cleanName,
                            "age" to safeAge,
                            "gender" to safeGender,
                            "status" to "waiting",
                            "roomId" to "",
                            "partnerName" to "",
                            "partnerAge" to 0L,
                            "partnerGender" to "",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    ownRef.set(
                        mapOf(
                            "userId" to uid,
                            "displayName" to cleanName,
                            "age" to safeAge,
                            "gender" to safeGender,
                            "status" to "waiting",
                            "roomId" to "",
                            "partnerName" to "",
                            "partnerAge" to 0L,
                            "partnerGender" to "",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                Result.success(QueueJoinOutcome.Waiting)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "chat_queue/$userId")
            Result.failure(e)
        }
    }

    fun observeOwnQueue(userId: String): Flow<ChatQueueDoc?> = flow {
        val uid = requireUserId(userId)
        val docRef = db.collection("chat_queue").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            ChatQueueDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val fsError = extractFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeRoom(roomId: String, userId: String): Flow<ChatRoomDoc?> = flow {
        val uid = requireUserId(userId)
        val docRef = db.collection("chat_rooms").document(roomId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            ChatRoomDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val fsError = extractFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeMessages(roomId: String, userId: String): Flow<List<ChatMessageDoc>> = flow {
        val uid = requireUserId(userId)
        val path = "chat_rooms/$roomId/messages"
        emitAll(
            db.collection("chat_rooms").document(roomId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessageDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<ChatMessageDoc> { it.clientSeq }
                            .thenBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                    )
                }
                .catch { error ->
                    val fsError = extractFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendMessage(
        roomId: String,
        memberUids: List<String>,
        body: String,
        clientSeq: Long
    ): Result<Unit> {
        val trimmed = body.trim().take(500)
        require(trimmed.isNotEmpty()) { "Message cannot be empty." }
        val msgRef = db.collection("chat_rooms").document(roomId).collection("messages").document()
        return try {
            val uid = requireUserId()
            msgRef.set(
                mapOf(
                    "memberUids" to memberUids,
                    "senderId" to uid,
                    "body" to trimmed,
                    "clientSeq" to clientSeq,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }

    suspend fun endRoom(roomId: String): Result<Unit> {
        val path = "chat_rooms/$roomId"
        return try {
            val uid = requireUserId()
            db.collection("chat_rooms").document(roomId)
                .update(
                    mapOf(
                        "status" to "ended",
                        "endedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveQueue(userId: String): Result<Unit> {
        val path = "chat_queue/$userId"
        return try {
            val uid = requireUserId(userId)
            db.collection("chat_queue").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
