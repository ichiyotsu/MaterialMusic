package com.tokimusic.app.player

import android.Manifest
import android.app.KeyguardManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.annotation.SuppressLint
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.tokimusic.app.R

internal fun lyricNotificationText(
    enabled: Boolean,
    playing: Boolean,
    unlockedAndInteractive: Boolean,
    line: String?,
): String? = line?.trim()?.takeIf { enabled && playing && unlockedAndInteractive && it.isNotEmpty() }

/** The native MediaSession card keeps track metadata; this separate card is silent and private. */
internal class LiveLyricsNotification(
    private val context: Context,
    private val openPlayer: PendingIntent,
) {
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val keyguard = context.getSystemService(KeyguardManager::class.java)
    private val power = context.getSystemService(PowerManager::class.java)
    private var lastPost: Pair<String?, String>? = null
    private var channelCreated = false

    init { manager?.cancel(TAG, ID) }

    @SuppressLint("MissingPermission") // Explicitly granted at the point of posting, with a revocation-race guard.
    fun update(enabled: Boolean, playing: Boolean, trackKey: String?, line: String?) {
        val text = lyricNotificationText(
            enabled = enabled,
            playing = playing,
            unlockedAndInteractive = enabled && playing && power?.isInteractive == true && keyguard?.isKeyguardLocked == false,
            line = line,
        )
        if (text == null) { clear(); return }
        val next = trackKey to text
        if (next == lastPost) return
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            clear()
            return
        }
        if (manager?.areNotificationsEnabled() != true) { clear(); return }
        if (!channelCreated) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, context.getString(R.string.settings_live_lyrics), NotificationManager.IMPORTANCE_LOW).apply {
                    setSound(null, null)
                    enableVibration(false)
                    setShowBadge(false)
                    lockscreenVisibility = NotificationCompat.VISIBILITY_SECRET
                },
            )
            channelCreated = true
        }
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification_small)
            .setContentTitle(context.getString(R.string.settings_live_lyrics))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openPlayer)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setOngoing(true)
            .build()
        try {
            manager.notify(TAG, ID, notification)
            lastPost = next
        } catch (_: SecurityException) {
            clear()
        }
    }

    fun clear() {
        if (lastPost == null) return
        manager?.cancel(TAG, ID)
        lastPost = null
    }

    private companion object {
        const val CHANNEL = "live_lyrics"
        const val TAG = "live_lyrics"
        const val ID = 240716
    }
}
