package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.KontinueCatalog
import com.example.data.RewardClaimDoc

object KontinueNotifications {
    private const val PREFS_NAME = "kontinue_notification_prefs"
    private const val KEY_STREAK_ACTIVE = "streak_active"
    private const val KEY_LAST_OPEN_MILLIS = "last_open_millis"
    private const val KEY_LAST_LEVEL = "last_notified_level"
    private const val KEY_REWARD_30_NOTIFIED = "reward_30_notified"
    private const val KEY_REWARD_365_NOTIFIED = "reward_365_notified"
    private const val KEY_MISSED_NOTIFIED = "missed_notified"
    private const val KEY_CLAIM_STATUS_PREFIX = "claim_status_"

    private const val CHANNEL_INACTIVITY = "kontinue_inactivity_alerts"
    private const val CHANNEL_MILESTONES = "kontinue_milestones"

    private const val REQ_20H_WARNING = 4001
    private const val REQ_DAILY_MOTIVATION = 4002

    private const val NOTIF_20H_WARNING = 5001
    private const val NOTIF_DAILY_MOTIVATION = 5002
    private const val NOTIF_LEVEL_UP = 5003
    private const val NOTIF_REWARD_30 = 5004
    private const val NOTIF_REWARD_365 = 5005
    private const val NOTIF_MISSED_RESET = 5006

    const val ACTION_INACTIVITY_20H = "com.example.action.INACTIVITY_20H"
    const val ACTION_DAILY_MOTIVATION = "com.example.action.DAILY_MOTIVATION"

    private const val TWENTY_HOURS_MILLIS = 20L * 3_600_000L
    private const val TWENTY_FOUR_HOURS_MILLIS = 24L * 3_600_000L

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val inactivityChannel = NotificationChannel(
            CHANNEL_INACTIVITY,
            "20-Hour Rewards Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts you after 20 hours of inactivity so your Rewards progress does not reset."
        }
        val milestoneChannel = NotificationChannel(
            CHANNEL_MILESTONES,
            "Milestones & Updates",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Level ups, unlocked rewards, daily encouragement, and payout updates."
        }
        nm.createNotificationChannel(inactivityChannel)
        nm.createNotificationChannel(milestoneChannel)
    }

    fun onAppVisited(context: Context, isStreakActive: Boolean) {
        val appContext = context.applicationContext
        ensureChannels(appContext)
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        prefs.edit()
            .putBoolean(KEY_STREAK_ACTIVE, isStreakActive)
            .putLong(KEY_LAST_OPEN_MILLIS, now)
            .apply()

        if (isStreakActive) {
            scheduleReminders(appContext, now)
        } else {
            cancelReminders(appContext)
            prefs.edit()
                .remove(KEY_LAST_LEVEL)
                .remove(KEY_REWARD_30_NOTIFIED)
                .remove(KEY_REWARD_365_NOTIFIED)
                .remove(KEY_MISSED_NOTIFIED)
                .apply()
        }
    }

    fun rescheduleIfActiveOnBoot(context: Context) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_STREAK_ACTIVE, false)) return
        val lastOpen = prefs.getLong(KEY_LAST_OPEN_MILLIS, System.currentTimeMillis())
        ensureChannels(appContext)
        val now = System.currentTimeMillis()
        val elapsed = now - lastOpen
        if (elapsed >= TWENTY_HOURS_MILLIS) {
            post20HourWarning(appContext)
        } else {
            val trigger20h = lastOpen + TWENTY_HOURS_MILLIS
            val triggerDaily = now + TWENTY_FOUR_HOURS_MILLIS
            scheduleAlarmAt(appContext, ACTION_INACTIVITY_20H, REQ_20H_WARNING, trigger20h)
            scheduleAlarmAt(appContext, ACTION_DAILY_MOTIVATION, REQ_DAILY_MOTIVATION, triggerDaily)
        }
    }

    private fun scheduleReminders(context: Context, fromMillis: Long) {
        scheduleAlarmAt(
            context = context,
            action = ACTION_INACTIVITY_20H,
            requestCode = REQ_20H_WARNING,
            triggerAtMillis = fromMillis + TWENTY_HOURS_MILLIS
        )
        scheduleAlarmAt(
            context = context,
            action = ACTION_DAILY_MOTIVATION,
            requestCode = REQ_DAILY_MOTIVATION,
            triggerAtMillis = fromMillis + TWENTY_FOUR_HOURS_MILLIS
        )
    }

    fun cancelReminders(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(alarmPendingIntent(context, ACTION_INACTIVITY_20H, REQ_20H_WARNING))
        alarmManager.cancel(alarmPendingIntent(context, ACTION_DAILY_MOTIVATION, REQ_DAILY_MOTIVATION))
    }

    private fun scheduleAlarmAt(
        context: Context,
        action: String,
        requestCode: Int,
        triggerAtMillis: Long
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = alarmPendingIntent(context, action, requestCode)
        alarmManager.cancel(pi)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        } else {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    private fun alarmPendingIntent(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, KontinueReminderReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun handleAlarmAction(context: Context, action: String?) {
        val appContext = context.applicationContext
        ensureChannels(appContext)
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_STREAK_ACTIVE, false)) return

        val now = System.currentTimeMillis()
        val lastOpen = prefs.getLong(KEY_LAST_OPEN_MILLIS, 0L)

        when (action) {
            ACTION_INACTIVITY_20H -> {
                if (now - lastOpen >= TWENTY_HOURS_MILLIS - 10 * 60_000L) {
                    post20HourWarning(appContext)
                }
            }
            ACTION_DAILY_MOTIVATION -> {
                postDailyMotivation(appContext)
                scheduleAlarmAt(
                    appContext,
                    ACTION_DAILY_MOTIVATION,
                    REQ_DAILY_MOTIVATION,
                    now + TWENTY_FOUR_HOURS_MILLIS
                )
            }
        }
    }

    fun syncStateNotifications(
        context: Context,
        isStreakActive: Boolean,
        streakDays: Int,
        rewardDays: Int,
        checkInMissed: Boolean,
        claims: List<RewardClaimDoc>
    ) {
        val appContext = context.applicationContext
        ensureChannels(appContext)
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        if (isStreakActive) {
            val level = KontinueCatalog.levelForDays(streakDays)
            val prevLevel = prefs.getInt(KEY_LAST_LEVEL, 1)
            if (level.levelNumber > prevLevel && streakDays >= 1) {
                prefs.edit().putInt(KEY_LAST_LEVEL, level.levelNumber).apply()
                postNotification(
                    context = appContext,
                    channelId = CHANNEL_MILESTONES,
                    notificationId = NOTIF_LEVEL_UP,
                    title = "Level Up: ${level.fullTitle}!",
                    body = "You reached Day $streakDays. Keep going strong!"
                )
            }

            if (rewardDays >= 30 && !prefs.getBoolean(KEY_REWARD_30_NOTIFIED, false)) {
                prefs.edit().putBoolean(KEY_REWARD_30_NOTIFIED, true).apply()
                postNotification(
                    context = appContext,
                    channelId = CHANNEL_MILESTONES,
                    notificationId = NOTIF_REWARD_30,
                    title = "৳250 Cash Reward Unlocked!",
                    body = "You opened Kontinue for 30 days. Open Rewards to claim your payout."
                )
            }

            if (rewardDays >= 365 && !prefs.getBoolean(KEY_REWARD_365_NOTIFIED, false)) {
                prefs.edit().putBoolean(KEY_REWARD_365_NOTIFIED, true).apply()
                postNotification(
                    context = appContext,
                    channelId = CHANNEL_MILESTONES,
                    notificationId = NOTIF_REWARD_365,
                    title = "Cox’s Bazar Tour Unlocked!",
                    body = "Amazing 365-day achievement! Visit Rewards to claim your tour."
                )
            }

            val wasMissedNotified = prefs.getBoolean(KEY_MISSED_NOTIFIED, false)
            if (checkInMissed && !wasMissedNotified) {
                prefs.edit().putBoolean(KEY_MISSED_NOTIFIED, true).apply()
                postNotification(
                    context = appContext,
                    channelId = CHANNEL_INACTIVITY,
                    notificationId = NOTIF_MISSED_RESET,
                    title = "Rewards Progress Reset",
                    body = "You missed a day without opening Kontinue, so your Rewards progress reset to 0."
                )
            } else if (!checkInMissed && wasMissedNotified) {
                prefs.edit().putBoolean(KEY_MISSED_NOTIFIED, false).apply()
            }
        }

        claims.forEach { claim ->
            if (claim.id.isBlank()) return@forEach
            val key = KEY_CLAIM_STATUS_PREFIX + claim.id
            val oldStatus = prefs.getString(key, null)
            if (oldStatus == null) {
                prefs.edit().putString(key, claim.status).apply()
            } else if (oldStatus != claim.status && claim.status in listOf("Paid", "Rejected")) {
                prefs.edit().putString(key, claim.status).apply()
                val label = if (claim.kind == "cash") "৳${claim.amount} ${claim.method}" else "Cox’s Bazar Tour"
                val msg = if (claim.status == "Paid") {
                    "Your $label reward request has been marked Paid!"
                } else {
                    "Your $label reward request status was updated to Rejected."
                }
                postNotification(
                    context = appContext,
                    channelId = CHANNEL_MILESTONES,
                    notificationId = 6000 + (claim.id.hashCode() and 0x0FFF),
                    title = "Reward Request ${claim.status}",
                    body = msg
                )
            }
        }
    }

    private fun post20HourWarning(context: Context) {
        postNotification(
            context = context,
            channelId = CHANNEL_INACTIVITY,
            notificationId = NOTIF_20H_WARNING,
            title = "Open Kontinue or lose Rewards!",
            body = "You haven’t opened Kontinue for 20 hours. Open the app today or your Rewards program progress will reset to 0!"
        )
    }

    private fun postDailyMotivation(context: Context) {
        val quote = KontinueCatalog.QUOTES.random()
        postNotification(
            context = context,
            channelId = CHANNEL_MILESTONES,
            notificationId = NOTIF_DAILY_MOTIVATION,
            title = "Stay on track with Kontinue",
            body = quote
        )
    }

    private fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .setPriority(
                if (channelId == CHANNEL_INACTIVITY) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notif)
        }
    }
}
