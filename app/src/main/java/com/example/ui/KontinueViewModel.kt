package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminClaimItem
import com.example.data.AppPage
import com.example.data.ChatMessageDoc
import com.example.data.KontinueCatalog
import com.example.data.KontinueRepository
import com.example.data.LocalKontinueStore
import com.example.data.QueueJoinOutcome
import com.example.data.RewardClaimDoc
import com.example.data.StrangerChatRepository
import com.example.data.StreakSessionDoc
import com.example.data.ThemeMode
import com.example.data.UserStateDoc
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class DisplayChatMessage(
    val id: String,
    val text: String,
    val senderType: SenderType
) {
    enum class SenderType { ME, THEM, SYSTEM }
}

sealed interface ChatSessionState {
    data object Idle : ChatSessionState
    data class Searching(val showPracticeOption: Boolean = false) : ChatSessionState
    data class Room(
        val isDemo: Boolean,
        val roomId: String? = null,
        val memberUids: List<String> = emptyList(),
        val partnerName: String = "Stranger",
        val partnerAge: Int = 0,
        val partnerGender: String = "",
        val connected: Boolean = true
    ) : ChatSessionState
}

class KontinueViewModel(
    private val localStore: LocalKontinueStore,
    private val kontinueRepo: KontinueRepository?,
    private val chatRepo: StrangerChatRepository?,
    val currentUserId: String?,
    val userEmail: String? = null
) : ViewModel() {

    val isAdmin: Boolean =
        currentUserId != null && kontinueRepo != null && KontinueCatalog.isAdminEmail(userEmail)

    private companion object {
        const val TAG = "KontinueVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }

    private fun extractFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    val userState: StateFlow<UiState<UserStateDoc>> = run {
        val repo = kontinueRepo
        if (currentUserId == null || repo == null) {
            localStore.userState
                .map<UserStateDoc, UiState<UserStateDoc>> { UiState.Success(it) }
                .stateIn(
                    viewModelScope,
                    SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    UiState.Success(localStore.userState.value)
                )
        } else {
            repo.observeUserState(currentUserId)
                .map<UserStateDoc?, UiState<UserStateDoc>> { doc ->
                    UiState.Success(doc ?: UserStateDoc(userId = currentUserId))
                }
                .catch { error ->
                    val fsError = extractFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    val root = fsError ?: error
                    Log.w(TAG, "Error observing user state", root)
                    emit(UiState.Error(root.message ?: "Failed to load user state"))
                }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)
        }
    }

    val sessionsState: StateFlow<UiState<List<StreakSessionDoc>>> = run {
        val repo = kontinueRepo
        if (currentUserId == null || repo == null) {
            localStore.sessions
                .map<List<StreakSessionDoc>, UiState<List<StreakSessionDoc>>> { UiState.Success(it) }
                .stateIn(
                    viewModelScope,
                    SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    UiState.Success(localStore.sessions.value)
                )
        } else {
            repo.observeSessions(currentUserId)
                .map<List<StreakSessionDoc>, UiState<List<StreakSessionDoc>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = extractFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    val root = fsError ?: error
                    Log.w(TAG, "Error observing sessions", root)
                    emit(UiState.Error(root.message ?: "Failed to load history"))
                }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)
        }
    }

    val claimsState: StateFlow<UiState<List<RewardClaimDoc>>> = run {
        val repo = kontinueRepo
        if (currentUserId == null || repo == null) {
            localStore.claims
                .map<List<RewardClaimDoc>, UiState<List<RewardClaimDoc>>> { UiState.Success(it) }
                .stateIn(
                    viewModelScope,
                    SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    UiState.Success(localStore.claims.value)
                )
        } else {
            repo.observeClaims(currentUserId)
                .map<List<RewardClaimDoc>, UiState<List<RewardClaimDoc>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = extractFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    val root = fsError ?: error
                    Log.w(TAG, "Error observing claims", root)
                    emit(UiState.Error(root.message ?: "Failed to load reward requests"))
                }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)
        }
    }

    val adminClaimsState: StateFlow<UiState<List<AdminClaimItem>>> = run {
        val repo = kontinueRepo
        if (!isAdmin || repo == null) {
            MutableStateFlow(UiState.Success(emptyList()))
        } else {
            repo.observeAllClaimsAdmin()
                .map<List<AdminClaimItem>, UiState<List<AdminClaimItem>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = extractFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    val root = fsError ?: error
                    Log.w(TAG, "Error observing admin claims", root)
                    emit(UiState.Error(root.message ?: "Failed to load payment requests"))
                }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)
        }
    }

    val adminUsersState: StateFlow<UiState<List<UserStateDoc>>> = run {
        val repo = kontinueRepo
        if (!isAdmin || repo == null) {
            MutableStateFlow(UiState.Success(emptyList()))
        } else {
            repo.observeAllUsersAdmin()
                .map<List<UserStateDoc>, UiState<List<UserStateDoc>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = extractFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    val root = fsError ?: error
                    Log.w(TAG, "Error observing admin users", root)
                    emit(UiState.Error(root.message ?: "Failed to load users"))
                }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)
        }
    }

    private val _adminSessionsByUser = MutableStateFlow<Map<String, UiState<List<StreakSessionDoc>>>>(emptyMap())
    val adminSessionsByUser: StateFlow<Map<String, UiState<List<StreakSessionDoc>>>> = _adminSessionsByUser.asStateFlow()

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    private val _currentPage = MutableStateFlow(AppPage.HOME)
    val currentPage: StateFlow<AppPage> = _currentPage.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _quoteIndex = MutableStateFlow(Random.nextInt(KontinueCatalog.QUOTES.size))
    val quoteIndex: StateFlow<Int> = _quoteIndex.asStateFlow()

    private val _chatState = MutableStateFlow<ChatSessionState>(ChatSessionState.Idle)
    val chatState: StateFlow<ChatSessionState> = _chatState.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<DisplayChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<DisplayChatMessage>> = _chatMessages.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private var queueObserveJob: Job? = null
    private var roomObserveJob: Job? = null
    private var messagesObserveJob: Job? = null
    private var practiceTimerJob: Job? = null
    private var demoReplyJob: Job? = null
    private var clientSeqCounter = 1L
    private var lastAutoVisitDayKeyAttempted = -1L

    init {
        val repo = kontinueRepo
        if (currentUserId != null && repo != null) {
            viewModelScope.launch {
                if (localStore.hasMeaningfulData()) {
                    val migrated = repo.migrateLocalDataIfEmpty(
                        userId = currentUserId,
                        localState = localStore.userState.value,
                        localSessions = localStore.sessions.value,
                        localClaims = localStore.claims.value
                    )
                    if (migrated.getOrNull() == true) {
                        localStore.clearSyncedLocalHistoryAndStreak()
                    }
                }
                repo.ensureUserState(currentUserId)
            }
        }
        viewModelScope.launch {
            var lastVisitCheckAt = 0L
            while (true) {
                val now = System.currentTimeMillis()
                _nowMillis.value = now
                val currentDoc = (userState.value as? UiState.Success)?.data
                if (currentDoc != null && currentDoc.activeStartMillis > 0L && now - lastVisitCheckAt >= 5_000L) {
                    lastVisitCheckAt = now
                    recordDailyAppOpenIfNeeded(currentDoc, now)
                }
                delay(1000L)
            }
        }
    }

    fun onAppResumed() {
        val now = System.currentTimeMillis()
        _nowMillis.value = now
        lastAutoVisitDayKeyAttempted = -1L
        val currentDoc = (userState.value as? UiState.Success)?.data ?: return
        if (currentDoc.activeStartMillis > 0L) {
            recordDailyAppOpenIfNeeded(currentDoc, now)
        }
    }

    private fun recordDailyAppOpenIfNeeded(currentDoc: UserStateDoc, nowMillis: Long) {
        if (currentDoc.activeStartMillis <= 0L) return
        val todayKey = KontinueCatalog.currentLocalDayKey(nowMillis)
        if (currentDoc.lastCheckInDayKey == todayKey) {
            lastAutoVisitDayKeyAttempted = todayKey
            return
        }
        if (lastAutoVisitDayKeyAttempted == todayKey) return
        lastAutoVisitDayKeyAttempted = todayKey

        val repo = kontinueRepo
        if (currentUserId == null || repo == null) {
            localStore.recordDailyAppOpen(todayKey)
        } else {
            viewModelScope.launch {
                repo.recordDailyAppOpen(currentUserId, currentDoc, todayKey)
            }
        }
    }

    fun navigateTo(page: AppPage) {
        _currentPage.value = page
    }

    fun clearActionError() {
        _actionError.value = null
    }

    fun startStreak() {
        lastAutoVisitDayKeyAttempted = KontinueCatalog.currentLocalDayKey(System.currentTimeMillis())
        val repo = kontinueRepo
        if (currentUserId == null || repo == null) {
            localStore.startStreak()
            return
        }
        viewModelScope.launch {
            repo.startStreak(currentUserId).onFailure {
                _actionError.value = it.localizedMessage ?: "Could not start streak."
            }
        }
    }

    fun quitStreak(startMillis: Long, reason: String, onDone: () -> Unit) {
        val repo = kontinueRepo
        if (currentUserId == null || repo == null) {
            localStore.quitStreak(startMillis, reason)
                .onSuccess {
                    _quoteIndex.value = Random.nextInt(KontinueCatalog.QUOTES.size)
                    onDone()
                }
                .onFailure {
                    _actionError.value = it.localizedMessage ?: "Could not end session."
                }
            return
        }
        viewModelScope.launch {
            repo.quitStreak(currentUserId, startMillis, reason)
                .onSuccess {
                    _quoteIndex.value = Random.nextInt(KontinueCatalog.QUOTES.size)
                    onDone()
                }
                .onFailure {
                    _actionError.value = it.localizedMessage ?: "Could not end session."
                }
        }
    }

    fun deleteSession(sessionId: String) {
        val repo = kontinueRepo
        if (currentUserId == null || repo == null) {
            localStore.deleteSession(sessionId)
            return
        }
        viewModelScope.launch {
            repo.deleteSession(currentUserId, sessionId).onFailure {
                _actionError.value = it.localizedMessage ?: "Could not delete session."
            }
        }
    }

    fun clearHistory(onDone: () -> Unit) {
        val repo = kontinueRepo
        if (currentUserId == null || repo == null) {
            localStore.clearHistory()
            onDone()
            return
        }
        viewModelScope.launch {
            repo.clearHistory(currentUserId)
                .onSuccess { onDone() }
                .onFailure { _actionError.value = it.localizedMessage ?: "Could not clear history." }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        val repo = kontinueRepo
        if (currentUserId == null || repo == null) {
            localStore.setThemeMode(mode)
            return
        }
        viewModelScope.launch {
            repo.setThemeMode(currentUserId, mode).onFailure {
                _actionError.value = it.localizedMessage ?: "Could not update theme."
            }
        }
    }

    fun setProtectEnabled(enabled: Boolean) {
        val repo = kontinueRepo
        if (currentUserId == null || repo == null) {
            localStore.setProtectEnabled(enabled)
            return
        }
        viewModelScope.launch {
            repo.setProtectEnabled(currentUserId, enabled).onFailure {
                _actionError.value = it.localizedMessage ?: "Could not update protection mode."
            }
        }
    }

    fun toggleProtectStep(index: Int, currentSteps: List<Boolean>) {
        val repo = kontinueRepo
        if (currentUserId == null || repo == null) {
            localStore.toggleProtectStep(index)
            return
        }
        viewModelScope.launch {
            repo.toggleProtectStep(currentUserId, index, currentSteps).onFailure {
                _actionError.value = it.localizedMessage ?: "Could not update checklist."
            }
        }
    }

    fun submitRewardClaim(
        kind: String,
        method: String,
        fullName: String,
        mobileNumber: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val repo = kontinueRepo
        if (currentUserId == null || repo == null) {
            localStore.submitRewardClaim(kind, method, fullName, mobileNumber)
                .onSuccess { onSuccess() }
                .onFailure { onError(it.localizedMessage ?: "Could not submit reward request.") }
            return
        }
        viewModelScope.launch {
            repo.submitRewardClaim(currentUserId, kind, method, fullName, mobileNumber)
                .onSuccess { onSuccess() }
                .onFailure { onError(it.localizedMessage ?: "Could not submit reward request.") }
        }
    }

    fun updateAdminClaimStatus(
        ownerUserId: String,
        claimId: String,
        newStatus: String
    ) {
        val repo = kontinueRepo
        if (!isAdmin || repo == null) return
        viewModelScope.launch {
            repo.updateClaimStatusAdmin(ownerUserId, claimId, newStatus)
                .onFailure {
                    _actionError.value = it.localizedMessage ?: "Could not update payment status."
                }
        }
    }

    fun loadUserSessionsForAdmin(targetUserId: String) {
        val repo = kontinueRepo
        if (!isAdmin || repo == null || targetUserId.isBlank()) return
        val existing = _adminSessionsByUser.value[targetUserId]
        if (existing is UiState.Loading) return
        _adminSessionsByUser.value = _adminSessionsByUser.value + (targetUserId to UiState.Loading)
        viewModelScope.launch {
            repo.getUserSessionsAdmin(targetUserId)
                .onSuccess { list ->
                    _adminSessionsByUser.value = _adminSessionsByUser.value + (targetUserId to UiState.Success(list))
                }
                .onFailure { err ->
                    _adminSessionsByUser.value = _adminSessionsByUser.value + (
                        targetUserId to UiState.Error(err.localizedMessage ?: "Failed to load sessions")
                    )
                }
        }
    }

    fun findStranger(name: String, ageText: String, gender: String) {
        val trimmedAge = ageText.trim()
        val parsedAge = if (trimmedAge.isEmpty()) 0 else trimmedAge.toIntOrNull() ?: -1
        if (parsedAge != 0 && parsedAge !in 18..99) {
            _chatError.value = "Stranger chat is only for people 18 and over."
            return
        }
        _chatError.value = null
        cancelChatJobs()
        _chatMessages.value = emptyList()

        val kRepo = kontinueRepo
        val cRepo = chatRepo
        if (currentUserId == null || kRepo == null || cRepo == null) {
            localStore.saveChatProfile(name, parsedAge, gender)
            _chatState.value = ChatSessionState.Searching(showPracticeOption = true)
            practiceTimerJob = viewModelScope.launch {
                delay(1200L)
                startPracticeChat()
            }
            return
        }

        _chatState.value = ChatSessionState.Searching(showPracticeOption = false)
        viewModelScope.launch {
            kRepo.saveChatProfile(currentUserId, name, parsedAge, gender)
            val result = cRepo.findOrJoinQueue(currentUserId, name, parsedAge, gender)
            result.onSuccess { outcome ->
                when (outcome) {
                    is QueueJoinOutcome.Matched -> {
                        enterLiveRoom(
                            roomId = outcome.roomId,
                            memberUids = outcome.memberUids,
                            partnerName = outcome.partnerName,
                            partnerAge = outcome.partnerAge,
                            partnerGender = outcome.partnerGender
                        )
                    }
                    QueueJoinOutcome.Waiting -> {
                        observeQueueForMatch(currentUserId)
                        practiceTimerJob = viewModelScope.launch {
                            delay(4000L)
                            val cur = _chatState.value
                            if (cur is ChatSessionState.Searching) {
                                _chatState.value = cur.copy(showPracticeOption = true)
                            }
                        }
                    }
                }
            }.onFailure { err ->
                _chatState.value = ChatSessionState.Idle
                _chatError.value = err.localizedMessage ?: "Could not connect to chat."
            }
        }
    }

    private fun observeQueueForMatch(uid: String) {
        val cRepo = chatRepo ?: return
        queueObserveJob?.cancel()
        queueObserveJob = viewModelScope.launch {
            cRepo.observeOwnQueue(uid)
                .catch { error ->
                    val fsError = extractFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                    _chatError.value = (fsError ?: error).localizedMessage ?: "Queue error."
                    _chatState.value = ChatSessionState.Idle
                }
                .collect { queueDoc ->
                    if (queueDoc != null && queueDoc.status == "matched" && queueDoc.roomId.isNotBlank()) {
                        queueObserveJob?.cancel()
                        practiceTimerJob?.cancel()
                        enterLiveRoom(
                            roomId = queueDoc.roomId,
                            memberUids = listOf(uid),
                            partnerName = queueDoc.partnerName.ifBlank { "Stranger" },
                            partnerAge = queueDoc.partnerAge.toInt(),
                            partnerGender = queueDoc.partnerGender
                        )
                    }
                }
        }
    }

    private fun enterLiveRoom(
        roomId: String,
        memberUids: List<String>,
        partnerName: String,
        partnerAge: Int,
        partnerGender: String
    ) {
        val uid = currentUserId ?: return
        practiceTimerJob?.cancel()
        queueObserveJob?.cancel()
        clientSeqCounter = 1L

        _chatState.value = ChatSessionState.Room(
            isDemo = false,
            roomId = roomId,
            memberUids = memberUids,
            partnerName = partnerName,
            partnerAge = partnerAge,
            partnerGender = partnerGender,
            connected = true
        )
        val systemIntro = DisplayChatMessage(
            id = "sys_intro",
            text = "You’re connected with $partnerName. Say hi!",
            senderType = DisplayChatMessage.SenderType.SYSTEM
        )
        _chatMessages.value = listOf(systemIntro)

        val cRepo = chatRepo ?: return
        roomObserveJob?.cancel()
        roomObserveJob = viewModelScope.launch {
            cRepo.observeRoom(roomId, uid)
                .catch { error ->
                    val fsError = extractFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                }
                .collect { room ->
                    if (room != null) {
                        val current = _chatState.value
                        if (current is ChatSessionState.Room && current.roomId == roomId) {
                            val updatedMembers = if (room.memberUids.size == 2) room.memberUids else current.memberUids
                            if (room.status == "ended" && current.connected) {
                                _chatState.value = current.copy(memberUids = updatedMembers, connected = false)
                                _chatMessages.value = _chatMessages.value + DisplayChatMessage(
                                    id = "sys_left_${System.currentTimeMillis()}",
                                    text = if (room.endedBy == uid) "You ended the chat." else "The stranger left the chat.",
                                    senderType = DisplayChatMessage.SenderType.SYSTEM
                                )
                            } else if (updatedMembers != current.memberUids) {
                                _chatState.value = current.copy(memberUids = updatedMembers)
                            }
                        }
                    }
                }
        }

        messagesObserveJob?.cancel()
        messagesObserveJob = viewModelScope.launch {
            cRepo.observeMessages(roomId, uid)
                .catch { error ->
                    val fsError = extractFirestoreError(error)
                    if (fsError == null && error is CancellationException) throw error
                }
                .collect { docs: List<ChatMessageDoc> ->
                    val mapped = docs.map { m ->
                        DisplayChatMessage(
                            id = m.id,
                            text = m.body,
                            senderType = if (m.senderId == uid) {
                                DisplayChatMessage.SenderType.ME
                            } else {
                                DisplayChatMessage.SenderType.THEM
                            }
                        )
                    }
                    val currentRoom = _chatState.value as? ChatSessionState.Room
                    val endedNotice = if (currentRoom != null && !currentRoom.connected) {
                        listOf(
                            DisplayChatMessage(
                                id = "sys_ended",
                                text = "Disconnected.",
                                senderType = DisplayChatMessage.SenderType.SYSTEM
                            )
                        )
                    } else {
                        emptyList()
                    }
                    _chatMessages.value = listOf(systemIntro) + mapped + endedNotice
                }
        }
    }

    fun startPracticeChat() {
        val uid = currentUserId
        val cRepo = chatRepo
        if (uid != null && cRepo != null) {
            viewModelScope.launch {
                cRepo.leaveQueue(uid)
            }
        }
        cancelChatJobs()
        val persona = KontinueCatalog.DEMO_PERSONAS.random()
        _chatState.value = ChatSessionState.Room(
            isDemo = true,
            partnerName = persona.name,
            partnerAge = persona.age,
            partnerGender = persona.gender,
            connected = true
        )
        val note = if (uid == null) {
            "Practice mode: sign in with Gmail from the menu to match with live users."
        } else {
            "Practice mode: no live stranger is online, so replies are simulated."
        }
        _chatMessages.value = listOf(
            DisplayChatMessage("sys_1", "You’re connected with ${persona.name}. Say hi!", DisplayChatMessage.SenderType.SYSTEM),
            DisplayChatMessage("sys_2", note, DisplayChatMessage.SenderType.SYSTEM)
        )
    }

    fun sendChatMessage(body: String) {
        val text = body.trim().take(500)
        if (text.isEmpty()) return
        val room = _chatState.value as? ChatSessionState.Room ?: return
        if (!room.connected) return

        if (room.isDemo) {
            _chatMessages.value = _chatMessages.value + DisplayChatMessage(
                id = "me_${System.currentTimeMillis()}_${clientSeqCounter++}",
                text = text,
                senderType = DisplayChatMessage.SenderType.ME
            )
            demoReplyJob?.cancel()
            demoReplyJob = viewModelScope.launch {
                delay(Random.nextLong(900L, 1800L))
                val latest = _chatState.value as? ChatSessionState.Room
                if (latest != null && latest.isDemo && latest.connected) {
                    _chatMessages.value = _chatMessages.value + DisplayChatMessage(
                        id = "them_${System.currentTimeMillis()}_${clientSeqCounter++}",
                        text = KontinueCatalog.DEMO_REPLIES.random(),
                        senderType = DisplayChatMessage.SenderType.THEM
                    )
                }
            }
        } else if (room.roomId != null && room.memberUids.size == 2) {
            val cRepo = chatRepo ?: return
            val seq = clientSeqCounter++
            viewModelScope.launch {
                cRepo.sendMessage(room.roomId, room.memberUids, text, seq).onFailure {
                    _chatMessages.value = _chatMessages.value + DisplayChatMessage(
                        id = "err_${System.currentTimeMillis()}",
                        text = "Message failed to send.",
                        senderType = DisplayChatMessage.SenderType.SYSTEM
                    )
                }
            }
        }
    }

    fun leaveChatToIdle() {
        val current = _chatState.value
        val uid = currentUserId
        val cRepo = chatRepo
        cancelChatJobs()
        if (uid != null && cRepo != null) {
            viewModelScope.launch {
                if (current is ChatSessionState.Searching) {
                    cRepo.leaveQueue(uid)
                } else if (current is ChatSessionState.Room && !current.isDemo && current.roomId != null && current.connected) {
                    cRepo.endRoom(current.roomId)
                }
            }
        }
        _chatMessages.value = emptyList()
        _chatState.value = ChatSessionState.Idle
    }

    fun nextStranger(name: String, ageText: String, gender: String) {
        val current = _chatState.value
        val uid = currentUserId
        val cRepo = chatRepo
        cancelChatJobs()
        if (uid != null && cRepo != null) {
            viewModelScope.launch {
                if (current is ChatSessionState.Room && !current.isDemo && current.roomId != null && current.connected) {
                    cRepo.endRoom(current.roomId)
                }
            }
        }
        findStranger(name, ageText, gender)
    }

    private fun cancelChatJobs() {
        queueObserveJob?.cancel()
        roomObserveJob?.cancel()
        messagesObserveJob?.cancel()
        practiceTimerJob?.cancel()
        demoReplyJob?.cancel()
    }

    override fun onCleared() {
        super.onCleared()
        cancelChatJobs()
    }
}
