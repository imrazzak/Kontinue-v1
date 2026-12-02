package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ThemeMode(val wireValue: String, val label: String) {
    LIGHT("light", "Light mode"),
    DARK("dark", "Dark mode"),
    SYSTEM("system", "System default");

    companion object {
        fun fromWire(value: String?): ThemeMode =
            entries.firstOrNull { it.wireValue == value } ?: SYSTEM
    }
}

enum class AppPage(val title: String) {
    HOME("Kontinue"),
    CHAT("Chat"),
    REWARDS("Rewards"),
    HISTORY("History"),
    LEVELS("Levels"),
    PROTECT("Content protection"),
    ADMIN("Admin panel")
}

@Keep
@IgnoreExtraProperties
data class UserStateDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val activeStartMillis: Long = 0L,
    val lastCheckInMillis: Long = 0L,
    val lastCheckInDayKey: Long = 0L,
    val rewardDays: Long = 0L,
    val checkInMissed: Boolean = false,
    val themeMode: String = ThemeMode.SYSTEM.wireValue,
    val protectEnabled: Boolean = false,
    val protectSteps: List<Boolean> = listOf(false, false, false),
    val chatName: String = "",
    val chatAge: Long = 0L,
    val chatGender: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StreakSessionDoc(
    @DocumentId val id: String = "",
    val startMillis: Long = 0L,
    val endMillis: Long = 0L,
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RewardClaimDoc(
    @DocumentId val id: String = "",
    val kind: String = "cash",
    val amount: Long = 0L,
    val method: String = "bKash",
    val fullName: String = "",
    val mobileNumber: String = "",
    val status: String = "Pending",
    val testClaim: Boolean = false,
    val claimedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class AdminClaimItem(
    val claimId: String,
    val ownerUserId: String,
    val claim: RewardClaimDoc
)

@Keep
@IgnoreExtraProperties
data class ChatQueueDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val age: Long = 0L,
    val gender: String = "",
    val status: String = "waiting",
    val roomId: String = "",
    val partnerName: String = "",
    val partnerAge: Long = 0L,
    val partnerGender: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatRoomDoc(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val status: String = "active",
    val endedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessageDoc(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val senderId: String = "",
    val body: String = "",
    val clientSeq: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class KontinueLevel(
    val levelNumber: Int,
    val minDays: Int,
    val name: String,
    val iconKey: String
) {
    val fullTitle: String get() = "Level $levelNumber · $name"
}

object KontinueCatalog {
    const val DAY_MILLIS = 86_400_000L
    const val CHECK_IN_WINDOW_MILLIS = 48L * 3_600_000L
    const val ADMIN_EMAIL = "imrazzakmahmud@gmail.com"

    fun isAdminEmail(email: String?): Boolean =
        email?.trim()?.equals(ADMIN_EMAIL, ignoreCase = true) == true

    val LEVELS = listOf(
        KontinueLevel(1, 0, "Clown", "clown"),
        KontinueLevel(2, 1, "Noob", "noob"),
        KontinueLevel(3, 3, "Novice", "novice"),
        KontinueLevel(4, 7, "Average", "average"),
        KontinueLevel(5, 15, "Advanced", "advanced"),
        KontinueLevel(6, 30, "Sigma", "sigma"),
        KontinueLevel(7, 45, "Chad", "chad"),
        KontinueLevel(8, 60, "Absolute Chad", "abschad"),
        KontinueLevel(9, 120, "Giga Chad", "giga"),
        KontinueLevel(10, 200, "Titan", "mountain"),
        KontinueLevel(11, 365, "Legend", "crown")
    )

    val QUOTES = listOf(
        "Discipline is choosing what you want most over what you want now.",
        "The urge passes. Your progress stays.",
        "Every day you hold on, you become stronger.",
        "You don’t have to be perfect, only consistent.",
        "Small wins every day build an unbreakable will.",
        "Today’s choice is tomorrow’s strength.",
        "Strong people are built one day at a time."
    )

    val QUIT_REASONS = listOf(
        "Strong urge",
        "Stress or anxiety",
        "Boredom",
        "Loneliness",
        "Triggered by content",
        "Lost motivation",
        "Other"
    )

    val PAYMENT_METHODS = listOf("bKash", "Nagad", "Mobile recharge")

    val CHAT_EMOJIS = listOf(
        "😀", "😂", "🤣", "😊", "😍", "😘", "😎", "🤔",
        "😅", "😢", "😭", "😡", "👍", "👎", "👏", "🙏",
        "💪", "🔥", "❤️", "💔", "🎉", "✨", "🌟", "💯",
        "😴", "🤝", "👋", "🙌", "😇", "🥳", "😜", "🤗",
        "😬", "🙄", "😏", "😮", "🤩", "😌", "🥺", "😤"
    )

    data class DemoPersona(val name: String, val age: Int, val gender: String)

    val DEMO_PERSONAS = listOf(
        DemoPersona("Rafi", 24, "m"),
        DemoPersona("Nusrat", 22, "f"),
        DemoPersona("Sam", 27, ""),
        DemoPersona("Tania", 25, "f"),
        DemoPersona("Arif", 29, "m")
    )

    val DEMO_REPLIES = listOf(
        "Hey!",
        "Hi, how are you?",
        "Where are you from?",
        "Nice to meet you",
        "What do you do?",
        "Haha, same here",
        "Tell me more",
        "That’s interesting"
    )

    fun levelForDays(days: Int): KontinueLevel {
        var current = LEVELS.first()
        for (lvl in LEVELS) {
            if (days >= lvl.minDays) current = lvl
        }
        return current
    }

    fun nextLevelAfter(days: Int): KontinueLevel? =
        LEVELS.firstOrNull { it.minDays > days }

    fun currentLocalDayKey(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = java.util.Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        return (cal.timeInMillis + cal.timeZone.getOffset(cal.timeInMillis)) / DAY_MILLIS
    }
}
