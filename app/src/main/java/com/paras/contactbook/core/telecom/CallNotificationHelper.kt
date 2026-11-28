package com.paras.contactbook.core.telecom

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Person
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.paras.contactbook.MainActivity
import com.paras.contactbook.R

class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            CallNotificationHelper.ACTION_ANSWER -> CallManager.answer()
            CallNotificationHelper.ACTION_DECLINE -> CallManager.hangUp()
            CallNotificationHelper.ACTION_MUTE -> CallManager.toggleMute()
            CallNotificationHelper.ACTION_SPEAKER -> CallManager.toggleSpeaker()
        }
    }
}

object CallNotificationHelper {
    private const val CHANNEL_ID = "nexus_incoming_calls"
    private const val NOTIFICATION_ID = 9001

    const val ACTION_ANSWER = "com.paras.contactbook.ACTION_ANSWER"
    const val ACTION_DECLINE = "com.paras.contactbook.ACTION_DECLINE"
    const val ACTION_MUTE = "com.paras.contactbook.ACTION_MUTE"
    const val ACTION_SPEAKER = "com.paras.contactbook.ACTION_SPEAKER"

    private fun ensureChannel(context: Context): NotificationManager {
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Voice Calls",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Incoming and ongoing call controls"
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
        return manager
    }

    private fun hasNotificationPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED

    private fun contentPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun actionPendingIntent(context: Context, requestCode: Int, action: String): PendingIntent {
        val intent = Intent(context, CallActionReceiver::class.java).setAction(action)
        return PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showIncomingCallNotification(
        context: Context,
        displayName: String,
        useFullScreenWake: Boolean
    ) {
        if (!hasNotificationPermission(context)) return
        val manager = ensureChannel(context)
        val fullScreenPending = contentPendingIntent(context)
        val answerPending = actionPendingIntent(context, 1, ACTION_ANSWER)
        val declinePending = actionPendingIntent(context, 2, ACTION_DECLINE)

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val caller = Person.Builder()
                .setName(displayName)
                .setImportant(true)
                .build()
            Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setStyle(Notification.CallStyle.forIncomingCall(caller, declinePending, answerPending))
                .setContentIntent(fullScreenPending)
                .setOngoing(true)
                .setCategory(Notification.CATEGORY_CALL)
                .apply {
                    if (useFullScreenWake) {
                        setFullScreenIntent(fullScreenPending, true)
                    }
                }
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(displayName)
                .setContentText("Incoming Call")
                .setContentIntent(fullScreenPending)
                .setOngoing(true)
                .apply {
                    if (useFullScreenWake) {
                        setFullScreenIntent(fullScreenPending, true)
                    }
                }
        }

        manager.notify(NOTIFICATION_ID, builder.build())
    }

    fun showOngoingCallNotification(
        context: Context,
        displayName: String,
        isMuted: Boolean,
        isSpeakerOn: Boolean,
        isOnHold: Boolean
    ) {
        if (!hasNotificationPermission(context)) return
        val manager = ensureChannel(context)
        val openUiPending = contentPendingIntent(context)
        val hangUpPending = actionPendingIntent(context, 2, ACTION_DECLINE)
        val mutePending = actionPendingIntent(context, 3, ACTION_MUTE)
        val speakerPending = actionPendingIntent(context, 4, ACTION_SPEAKER)

        val statusText = when {
            isOnHold -> "On Hold"
            isSpeakerOn && isMuted -> "Speaker • Muted"
            isSpeakerOn -> "Speaker On"
            isMuted -> "Muted"
            else -> "Ongoing Call"
        }

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val caller = Person.Builder()
                .setName(displayName)
                .setImportant(true)
                .build()
            Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setStyle(Notification.CallStyle.forOngoingCall(caller, hangUpPending))
                .setContentText(statusText)
                .setContentIntent(openUiPending)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setCategory(Notification.CATEGORY_CALL)
                .addAction(
                    Notification.Action.Builder(
                        null,
                        if (isMuted) "Unmute" else "Mute",
                        mutePending
                    ).build()
                )
                .addAction(
                    Notification.Action.Builder(
                        null,
                        if (isSpeakerOn) "Earpiece" else "Speaker",
                        speakerPending
                    ).build()
                )
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(displayName)
                .setContentText(statusText)
                .setContentIntent(openUiPending)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
        }

        manager.notify(NOTIFICATION_ID, builder.build())
    }

    fun cancelNotification(context: Context) {
        context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
    }
}