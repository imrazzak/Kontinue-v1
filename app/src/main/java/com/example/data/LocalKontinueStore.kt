package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class LocalKontinueStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _userState = MutableStateFlow(loadUserState())
    val userState: StateFlow<UserStateDoc> = _userState.asStateFlow()

    private val _sessions = MutableStateFlow(loadSessions())
    val sessions: StateFlow<List<StreakSessionDoc>> = _sessions.asStateFlow()

    private val _claims = MutableStateFlow(loadClaims())
    val claims: StateFlow<List<RewardClaimDoc>> = _claims.asStateFlow()

    fun startStreak() {
        val now = System.currentTimeMillis()
        val todayKey = KontinueCatalog.currentLocalDayKey(now)
        val updated = _userState.value.copy(
            activeStartMillis = now,
            lastCheckInMillis = now,
            lastCheckInDayKey = todayKey,
            rewardDays = 1L,
            checkInMissed = false
        )
        persistUserState(updated)
    }

    fun syncDailyCheckInResetIfMissed(todayKey: Long) {
        val cur = _userState.value
        if (cur.activeStartMillis <= 0L) return
        if (cur.lastCheckInDayKey > 0L && (todayKey - cur.lastCheckInDayKey) > 1L) {
            persistUserState(
                cur.copy(
                    rewardDays = 0L,
                    lastCheckInDayKey = todayKey,
                    lastCheckInMillis = System.currentTimeMillis(),
                    checkInMissed = true
                )
            )
        }
    }

    fun recordDailyAppOpen(todayKey: Long) {
        val cur = _userState.value
        if (cur.activeStartMillis <= 0L) return
        if (cur.lastCheckInDayKey == todayKey) return

        val now = System.currentTimeMillis()
        when {
            cur.lastCheckInDayKey == 0L -> {
                persistUserState(
                    cur.copy(
                        rewardDays = maxOf(1L, cur.rewardDays),
                        lastCheckInDayKey = todayKey,
                        lastCheckInMillis = now,
                        checkInMissed = false
                    )
                )
            }
            (todayKey - cur.lastCheckInDayKey) > 1L -> {
                // Missed at least one full day without opening app -> reset progress to 0
                persistUserState(
                    cur.copy(
                        rewardDays = 0L,
                        lastCheckInDayKey = todayKey,
                        lastCheckInMillis = now,
                        checkInMissed = true
                    )
                )
            }
            else -> {
                persistUserState(
                    cur.copy(
                        rewardDays = cur.rewardDays + 1L,
                        lastCheckInDayKey = todayKey,
                        lastCheckInMillis = now,
                        checkInMissed = false
                    )
                )
            }
        }
    }

    fun quitStreak(startMillis: Long, reason: String): Result<Unit> {
        val trimmed = reason.trim()
        if (trimmed.length !in 3..200) {
            return Result.failure(IllegalArgumentException("Quit reason must be between 3 and 200 characters."))
        }
        if (startMillis <= 0L) {
            return Result.failure(IllegalArgumentException("No active streak to quit."))
        }
        val endMillis = maxOf(System.currentTimeMillis(), startMillis)
        val newSession = StreakSessionDoc(
            id = UUID.randomUUID().toString(),
            startMillis = startMillis,
            endMillis = endMillis,
            reason = trimmed
        )
        val updatedSessions = (listOf(newSession) + _sessions.value).sortedByDescending { it.endMillis }
        persistSessions(updatedSessions)
        persistUserState(
            _userState.value.copy(
                activeStartMillis = 0L,
                lastCheckInDayKey = 0L,
                rewardDays = 0L,
                checkInMissed = false
            )
        )
        return Result.success(Unit)
    }

    fun deleteSession(sessionId: String) {
        val updated = _sessions.value.filterNot { it.id == sessionId }
        persistSessions(updated)
    }

    fun clearHistory() {
        persistSessions(emptyList())
    }

    fun setThemeMode(mode: ThemeMode) {
        persistUserState(_userState.value.copy(themeMode = mode.wireValue))
    }

    fun setProtectEnabled(enabled: Boolean) {
        persistUserState(_userState.value.copy(protectEnabled = enabled))
    }

    fun toggleProtectStep(index: Int) {
        if (index !in 0..2) return
        val cur = _userState.value
        val updatedSteps = List(3) { i ->
            val old = cur.protectSteps.getOrElse(i) { false }
            if (i == index) !old else old
        }
        persistUserState(cur.copy(protectSteps = updatedSteps))
    }

    fun submitRewardClaim(
        kind: String,
        method: String,
        fullName: String,
        mobileNumber: String
    ): Result<Unit> {
        if (kind != "cash" && kind != "tour") {
            return Result.failure(IllegalArgumentException("Invalid reward kind"))
        }
        val cleanNum = mobileNumber.filter { it.isDigit() }
        if (!Regex("^01[3-9]\\d{8}$").matches(cleanNum)) {
            return Result.failure(IllegalArgumentException("Enter a valid Bangladeshi mobile number (01XXXXXXXXX)."))
        }
        val trimmedName = fullName.trim().take(60)
        if (kind == "tour" && trimmedName.length < 2) {
            return Result.failure(IllegalArgumentException("Please enter your name."))
        }
        val claim = RewardClaimDoc(
            id = UUID.randomUUID().toString(),
            kind = kind,
            amount = if (kind == "cash") 250L else 0L,
            method = if (kind == "cash") method else "Tour",
            fullName = trimmedName,
            mobileNumber = cleanNum,
            status = "Pending",
            testClaim = false,
            claimedAtMillis = System.currentTimeMillis()
        )
        persistClaims((listOf(claim) + _claims.value).sortedByDescending { it.claimedAtMillis })
        return Result.success(Unit)
    }

    fun saveChatProfile(name: String, age: Int, gender: String) {
        val cleanName = name.trim().take(20)
        val safeAge = if (age in 18..99) age.toLong() else 0L
        val safeGender = if (gender in listOf("", "m", "f")) gender else ""
        persistUserState(
            _userState.value.copy(
                chatName = cleanName,
                chatAge = safeAge,
                chatGender = safeGender
            )
        )
    }

    fun hasMeaningfulData(): Boolean {
        val state = _userState.value
        return state.activeStartMillis > 0L ||
            state.rewardDays > 0L ||
            state.protectEnabled ||
            state.themeMode != ThemeMode.SYSTEM.wireValue ||
            _sessions.value.isNotEmpty() ||
            _claims.value.isNotEmpty()
    }

    fun clearSyncedLocalHistoryAndStreak() {
        persistSessions(emptyList())
        persistClaims(emptyList())
        persistUserState(
            _userState.value.copy(
                activeStartMillis = 0L,
                lastCheckInMillis = 0L,
                lastCheckInDayKey = 0L,
                rewardDays = 0L,
                checkInMissed = false
            )
        )
    }

    private fun persistUserState(doc: UserStateDoc) {
        _userState.value = doc
        val obj = JSONObject().apply {
            put("activeStartMillis", doc.activeStartMillis)
            put("lastCheckInMillis", doc.lastCheckInMillis)
            put("lastCheckInDayKey", doc.lastCheckInDayKey)
            put("rewardDays", doc.rewardDays)
            put("checkInMissed", doc.checkInMissed)
            put("themeMode", doc.themeMode)
            put("protectEnabled", doc.protectEnabled)
            put("protectSteps", JSONArray(doc.protectSteps))
            put("chatName", doc.chatName)
            put("chatAge", doc.chatAge)
            put("chatGender", doc.chatGender)
        }
        prefs.edit().putString(KEY_USER_STATE, obj.toString()).apply()
    }

    private fun persistSessions(list: List<StreakSessionDoc>) {
        _sessions.value = list
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("startMillis", s.startMillis)
                    put("endMillis", s.endMillis)
                    put("reason", s.reason)
                }
            )
        }
        prefs.edit().putString(KEY_SESSIONS, arr.toString()).apply()
    }

    private fun persistClaims(list: List<RewardClaimDoc>) {
        _claims.value = list
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("kind", c.kind)
                    put("amount", c.amount)
                    put("method", c.method)
                    put("fullName", c.fullName)
                    put("mobileNumber", c.mobileNumber)
                    put("status", c.status)
                    put("claimedAtMillis", c.claimedAtMillis)
                }
            )
        }
        prefs.edit().putString(KEY_CLAIMS, arr.toString()).apply()
    }

    private fun loadUserState(): UserStateDoc {
        val raw = prefs.getString(KEY_USER_STATE, null) ?: return UserStateDoc(userId = GUEST_USER_ID)
        return try {
            val obj = JSONObject(raw)
            val stepsJson = obj.optJSONArray("protectSteps")
            val steps = List(3) { idx -> stepsJson?.optBoolean(idx, false) ?: false }
            UserStateDoc(
                id = GUEST_USER_ID,
                userId = GUEST_USER_ID,
                activeStartMillis = obj.optLong("activeStartMillis", 0L),
                lastCheckInMillis = obj.optLong("lastCheckInMillis", 0L),
                lastCheckInDayKey = obj.optLong("lastCheckInDayKey", 0L),
                rewardDays = obj.optLong("rewardDays", 0L),
                checkInMissed = obj.optBoolean("checkInMissed", false),
                themeMode = obj.optString("themeMode", ThemeMode.SYSTEM.wireValue),
                protectEnabled = obj.optBoolean("protectEnabled", false),
                protectSteps = steps,
                chatName = obj.optString("chatName", ""),
                chatAge = obj.optLong("chatAge", 0L),
                chatGender = obj.optString("chatGender", "")
            )
        } catch (_: Exception) {
            UserStateDoc(userId = GUEST_USER_ID)
        }
    }

    private fun loadSessions(): List<StreakSessionDoc> {
        val raw = prefs.getString(KEY_SESSIONS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        StreakSessionDoc(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            startMillis = o.optLong("startMillis", 0L),
                            endMillis = o.optLong("endMillis", 0L),
                            reason = o.optString("reason", "")
                        )
                    )
                }
            }.sortedByDescending { it.endMillis }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun loadClaims(): List<RewardClaimDoc> {
        val raw = prefs.getString(KEY_CLAIMS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        RewardClaimDoc(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            kind = o.optString("kind", "cash"),
                            amount = o.optLong("amount", 0L),
                            method = o.optString("method", "bKash"),
                            fullName = o.optString("fullName", ""),
                            mobileNumber = o.optString("mobileNumber", ""),
                            status = o.optString("status", "Pending"),
                            testClaim = false,
                            claimedAtMillis = o.optLong("claimedAtMillis", 0L)
                        )
                    )
                }
            }.sortedByDescending { it.claimedAtMillis }
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        const val GUEST_USER_ID = "guest"
        private const val PREFS_NAME = "kontinue_local_store"
        private const val KEY_USER_STATE = "user_state_json"
        private const val KEY_SESSIONS = "sessions_json"
        private const val KEY_CLAIMS = "claims_json"
    }
}
