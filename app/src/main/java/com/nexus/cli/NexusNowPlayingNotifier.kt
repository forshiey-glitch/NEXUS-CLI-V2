package com.nexus.cli

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/** Notifikasi "Sedang diputar": judul, penyanyi, cover, serta tombol prev/play/next. */
class NexusNowPlayingNotifier(context: Context) {
    private val app = context.applicationContext
    private var lastKey = ""

    init {
        val channel = NotificationChannel(CHANNEL_ID, "Now Playing", NotificationManager.IMPORTANCE_LOW).apply {
            description = "Lagu yang sedang diputar di NEXUS"
            setShowBadge(false)
        }
        app.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun update(media: MediaState) {
        if (ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val manager = NotificationManagerCompat.from(app)
        if (!media.hasSession) {
            manager.cancel(NOTIF_ID)
            lastKey = ""
            return
        }
        val key = "${media.title}|${media.artist}|${media.isPlaying}|${media.albumArt?.generationId}"
        if (key == lastKey) return
        lastKey = key

        val open = PendingIntent.getActivity(
            app, 0, Intent(app, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        fun action(icon: Int, label: String, code: String, req: Int) = NotificationCompat.Action(
            icon, label,
            PendingIntent.getBroadcast(
                app, req, Intent(ACTION_MEDIA).setPackage(app.packageName).putExtra(EXTRA_CODE, code),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        )
        val notification = NotificationCompat.Builder(app, CHANNEL_ID)
            .setSmallIcon(if (media.isPlaying) R.drawable.ic_play else R.drawable.ic_pause)
            .setContentTitle(media.title)
            .setContentText(media.artist)
            .setSubText(media.source)
            .setLargeIcon(media.albumArt)
            .setContentIntent(open)
            .setOnlyAlertOnce(true)
            .setOngoing(media.isPlaying)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(action(R.drawable.ic_prev, "Sebelumnya", "prev", 1))
            .addAction(action(if (media.isPlaying) R.drawable.ic_pause else R.drawable.ic_play, if (media.isPlaying) "Jeda" else "Putar", "toggle", 2))
            .addAction(action(R.drawable.ic_next, "Berikutnya", "next", 3))
            .setStyle(androidx.media.app.NotificationCompat.MediaStyle().setShowActionsInCompactView(0, 1, 2))
            .build()
        manager.notify(NOTIF_ID, notification)
    }

    companion object {
        const val CHANNEL_ID = "nexus_now_playing"
        const val NOTIF_ID = 4107
        const val ACTION_MEDIA = "com.nexus.cli.NOW_PLAYING_ACTION"
        const val EXTRA_CODE = "code"
    }
}
