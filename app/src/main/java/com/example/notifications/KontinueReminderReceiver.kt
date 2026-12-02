package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class KontinueReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        when (action) {
            Intent.ACTION_BOOT_COMPLETED -> KontinueNotifications.rescheduleIfActiveOnBoot(context)
            KontinueNotifications.ACTION_INACTIVITY_20H,
            KontinueNotifications.ACTION_DAILY_MOTIVATION -> {
                KontinueNotifications.handleAlarmAction(context, action)
            }
        }
    }
}
