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

class KontinueRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUid != null) {
            check(uid == expectedUid) { "Signed-in user changed; refusing cross-user access." }
        }
        return uid
    }

    private fun requireAdminUser(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Admin must be signed in with Google.")
        check(KontinueCatalog.isAdminEmail(user.email)) { "Admin access restricted." }
        return user.uid
    }

    private fun extractFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    fun observeUserState(userId: String): Flow<UserStateDoc?> = flow {
        val uid = requireUserId(userId)
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserStateDoc::class.java,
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

    fun observeSessions(userId: String): Flow<List<StreakSessionDoc>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/sessions"
        emitAll(
            db.collection("users").document(uid).collection("sessions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StreakSessionDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.endMillis }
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

    fun observeClaims(userId: String): Flow<List<RewardClaimDoc>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/claims"
        emitAll(
            db.collection("users").document(uid).collection("claims")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RewardClaimDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.claimedAtMillis }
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

    suspend fun ensureUserState(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val currentEmail = auth.currentUser?.email?.trim()?.take(120) ?: ""
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "userEmail" to currentEmail,
                    "activeStartMillis" to 0L,
                    "lastCheckInMillis" to 0L,
                    "lastCheckInDayKey" to 0L,
                    "rewardDays" to 0L,
                    "checkInMissed" to false,
                    "themeMode" to ThemeMode.SYSTEM.wireValue,
                    "protectEnabled" to false,
                    "protectSteps" to listOf(false, false, false),
                    "chatName" to "",
                    "chatAge" to 0L,
                    "chatGender" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val existingEmail = snap.getString("userEmail") ?: ""
                val needsBackfill = !snap.contains("lastCheckInDayKey") ||
                    !snap.contains("rewardDays") ||
                    (existingEmail.isBlank() && currentEmail.isNotBlank())
                if (needsBackfill) {
                    docRef.update(
                        mapOf(
                            "userEmail" to existingEmail.ifBlank { currentEmail },
                            "lastCheckInDayKey" to (snap.getLong("lastCheckInDayKey") ?: 0L),
                            "rewardDays" to (snap.getLong("rewardDays") ?: 0L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun migrateLocalDataIfEmpty(
        userId: String,
        localState: UserStateDoc,
        localSessions: List<StreakSessionDoc>,
        localClaims: List<RewardClaimDoc>
    ): Result<Boolean> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val existingActive = (snap.getLong("activeStartMillis") ?: 0L) > 0L
            val existingSessions = userRef.collection("sessions").limit(1).get().await()
            val shouldMigrate = !snap.exists() || (!existingActive && existingSessions.isEmpty)
            if (!shouldMigrate) {
                return Result.success(false)
            }

            val batch = db.batch()
            val currentEmail = auth.currentUser?.email?.trim()?.take(120) ?: ""
            if (!snap.exists()) {
                batch.set(
                    userRef,
                    mapOf(
                        "userId" to uid,
                        "userEmail" to currentEmail,
                        "activeStartMillis" to localState.activeStartMillis,
                        "lastCheckInMillis" to localState.lastCheckInMillis,
                        "lastCheckInDayKey" to localState.lastCheckInDayKey,
                        "rewardDays" to localState.rewardDays,
                        "checkInMissed" to localState.checkInMissed,
                        "themeMode" to localState.themeMode,
                        "protectEnabled" to localState.protectEnabled,
                        "protectSteps" to List(3) { i -> localState.protectSteps.getOrElse(i) { false } },
                        "chatName" to localState.chatName,
                        "chatAge" to localState.chatAge,
                        "chatGender" to localState.chatGender,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    userRef,
                    mapOf(
                        "userEmail" to currentEmail.ifBlank { snap.getString("userEmail") ?: "" },
                        "activeStartMillis" to localState.activeStartMillis,
                        "lastCheckInMillis" to localState.lastCheckInMillis,
                        "lastCheckInDayKey" to localState.lastCheckInDayKey,
                        "rewardDays" to localState.rewardDays,
                        "checkInMissed" to localState.checkInMissed,
                        "themeMode" to localState.themeMode,
                        "protectEnabled" to localState.protectEnabled,
                        "protectSteps" to List(3) { i -> localState.protectSteps.getOrElse(i) { false } },
                        "chatName" to localState.chatName,
                        "chatAge" to localState.chatAge,
                        "chatGender" to localState.chatGender,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            localSessions.take(50).forEach { s ->
                if (s.startMillis > 0L && s.endMillis >= s.startMillis && s.reason.trim().length in 3..200) {
                    val sRef = userRef.collection("sessions").document()
                    batch.set(
                        sRef,
                        mapOf(
                            "startMillis" to s.startMillis,
                            "endMillis" to s.endMillis,
                            "reason" to s.reason.trim(),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            localClaims.take(20).forEach { c ->
                val cRef = userRef.collection("claims").document()
                batch.set(
                    cRef,
                    mapOf(
                        "kind" to c.kind,
                        "amount" to c.amount,
                        "method" to c.method,
                        "fullName" to c.fullName,
                        "mobileNumber" to c.mobileNumber,
                        "status" to "Pending",
                        "testClaim" to false,
                        "claimedAtMillis" to maxOf(1L, c.claimedAtMillis),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun startStreak(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val now = System.currentTimeMillis()
            val todayKey = KontinueCatalog.currentLocalDayKey(now)
            ensureUserState(uid).getOrThrow()
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "activeStartMillis" to now,
                        "lastCheckInMillis" to now,
                        "lastCheckInDayKey" to todayKey,
                        "rewardDays" to 1L,
                        "checkInMissed" to false,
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

    suspend fun syncDailyCheckInResetIfMissed(
        userId: String,
        current: UserStateDoc,
        todayKey: Long
    ): Result<Unit> {
        if (current.activeStartMillis <= 0L) return Result.success(Unit)
        val missedDay = current.lastCheckInDayKey > 0L && (todayKey - current.lastCheckInDayKey) > 1L
        if (!missedDay) return Result.success(Unit)
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "rewardDays" to 0L,
                        "lastCheckInDayKey" to todayKey,
                        "lastCheckInMillis" to System.currentTimeMillis(),
                        "checkInMissed" to true,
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

    suspend fun recordDailyAppOpen(
        userId: String,
        current: UserStateDoc,
        todayKey: Long
    ): Result<Unit> {
        if (current.activeStartMillis <= 0L) return Result.success(Unit)
        if (current.lastCheckInDayKey == todayKey) return Result.success(Unit)
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            ensureUserState(uid).getOrThrow()
            val now = System.currentTimeMillis()
            val updates = when {
                current.lastCheckInDayKey == 0L -> mapOf(
                    "rewardDays" to maxOf(1L, current.rewardDays),
                    "lastCheckInDayKey" to todayKey,
                    "lastCheckInMillis" to now,
                    "checkInMissed" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                (todayKey - current.lastCheckInDayKey) > 1L -> mapOf(
                    "rewardDays" to 0L,
                    "lastCheckInDayKey" to todayKey,
                    "lastCheckInMillis" to now,
                    "checkInMissed" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                else -> mapOf(
                    "rewardDays" to (current.rewardDays + 1L),
                    "lastCheckInDayKey" to todayKey,
                    "lastCheckInMillis" to now,
                    "checkInMissed" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            db.collection("users").document(uid)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun quitStreak(userId: String, startMillis: Long, reason: String): Result<Unit> {
        val trimmed = reason.trim()
        require(trimmed.length in 3..200) { "Quit reason must be between 3 and 200 characters." }
        require(startMillis > 0L) { "No active streak to quit." }
        val userRef = db.collection("users").document(userId)
        val sessionRef = userRef.collection("sessions").document()
        return try {
            val uid = requireUserId(userId)
            val endMillis = maxOf(System.currentTimeMillis(), startMillis)
            val batch = db.batch()
            batch.set(
                sessionRef,
                mapOf(
                    "startMillis" to startMillis,
                    "endMillis" to endMillis,
                    "reason" to trimmed,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "activeStartMillis" to 0L,
                    "lastCheckInDayKey" to 0L,
                    "rewardDays" to 0L,
                    "checkInMissed" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, sessionRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteSession(userId: String, sessionId: String): Result<Unit> {
        val path = "users/$userId/sessions/$sessionId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("sessions").document(sessionId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearHistory(userId: String): Result<Unit> {
        val path = "users/$userId/sessions"
        return try {
            val uid = requireUserId(userId)
            val colRef = db.collection("users").document(uid).collection("sessions")
            val docs = colRef.get().await().documents
            if (docs.isNotEmpty()) {
                for (chunk in docs.chunked(400)) {
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun setThemeMode(userId: String, mode: ThemeMode): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            ensureUserState(uid).getOrThrow()
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "themeMode" to mode.wireValue,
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

    suspend fun setProtectEnabled(userId: String, enabled: Boolean): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            ensureUserState(uid).getOrThrow()
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "protectEnabled" to enabled,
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

    suspend fun toggleProtectStep(
        userId: String,
        index: Int,
        currentSteps: List<Boolean>
    ): Result<Unit> {
        require(index in 0..2) { "Step index must be 0..2" }
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            ensureUserState(uid).getOrThrow()
            val updated = List(3) { i ->
                val cur = currentSteps.getOrElse(i) { false }
                if (i == index) !cur else cur
            }
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "protectSteps" to updated,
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

    suspend fun submitRewardClaim(
        userId: String,
        kind: String,
        method: String,
        fullName: String,
        mobileNumber: String
    ): Result<Unit> {
        require(kind == "cash" || kind == "tour") { "Invalid reward kind" }
        val cleanNum = mobileNumber.filter { it.isDigit() }
        require(Regex("^01[3-9]\\d{8}$").matches(cleanNum)) {
            "Enter a valid Bangladeshi mobile number (01XXXXXXXXX)."
        }
        val trimmedName = fullName.trim().take(60)
        if (kind == "tour") {
            require(trimmedName.length >= 2) { "Please enter your name." }
        }
        val claimRef = db.collection("users").document(userId).collection("claims").document()
        return try {
            val uid = requireUserId(userId)
            val resolvedMethod = if (kind == "cash") method else "Tour"
            val resolvedAmount = if (kind == "cash") 250L else 0L
            db.collection("users").document(uid).collection("claims").document(claimRef.id)
                .set(
                    mapOf(
                        "kind" to kind,
                        "amount" to resolvedAmount,
                        "method" to resolvedMethod,
                        "fullName" to trimmedName,
                        "mobileNumber" to cleanNum,
                        "status" to "Pending",
                        "testClaim" to false,
                        "claimedAtMillis" to System.currentTimeMillis(),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, claimRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveChatProfile(
        userId: String,
        name: String,
        age: Int,
        gender: String
    ): Result<Unit> {
        val cleanName = name.trim().take(20)
        require(age == 0 || age in 18..99) { "Age must be 18 or over." }
        require(gender in listOf("", "m", "f")) { "Invalid gender value." }
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            ensureUserState(uid).getOrThrow()
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "chatName" to cleanName,
                        "chatAge" to age.toLong(),
                        "chatGender" to gender,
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

    fun observeAllClaimsAdmin(): Flow<List<AdminClaimItem>> = flow {
        requireAdminUser()
        val path = "collectionGroup/claims"
        emitAll(
            db.collectionGroup("claims")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        val claim = doc.toObject(
                            RewardClaimDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: return@mapNotNull null
                        val ownerUserId = doc.reference.parent.parent?.id ?: ""
                        if (ownerUserId.isBlank()) return@mapNotNull null
                        AdminClaimItem(
                            claimId = doc.id,
                            ownerUserId = ownerUserId,
                            claim = claim
                        )
                    }.sortedByDescending { it.claim.claimedAtMillis }
                }
                .catch { error ->
                    val fsError = extractFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (KontinueCatalog.isAdminEmail(auth.currentUser?.email)) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllUsersAdmin(): Flow<List<UserStateDoc>> = flow {
        requireAdminUser()
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserStateDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<UserStateDoc> { it.activeStartMillis > 0L }
                            .thenByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                    )
                }
                .catch { error ->
                    val fsError = extractFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    if (KontinueCatalog.isAdminEmail(auth.currentUser?.email)) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun getUserSessionsAdmin(targetUserId: String): Result<List<StreakSessionDoc>> {
        val path = "users/$targetUserId/sessions"
        return try {
            requireAdminUser()
            val snapshot = db.collection("users")
                .document(targetUserId)
                .collection("sessions")
                .get()
                .await()
            val sessions = snapshot.toObjects(
                StreakSessionDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedByDescending { it.endMillis }
            Result.success(sessions)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun updateClaimStatusAdmin(
        ownerUserId: String,
        claimId: String,
        newStatus: String
    ): Result<Unit> {
        require(newStatus in listOf("Pending", "Paid", "Rejected")) {
            "Invalid status value: $newStatus"
        }
        require(ownerUserId.isNotBlank() && claimId.isNotBlank()) { "Invalid claim reference." }
        val path = "users/$ownerUserId/claims/$claimId"
        return try {
            requireAdminUser()
            db.collection("users")
                .document(ownerUserId)
                .collection("claims")
                .document(claimId)
                .update(mapOf("status" to newStatus))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
