package com.example.planner

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

/**
 * Pomocník na prehrávanie ukážok a upozornení z 20 sci-fi zvukov.
 */
object SciFiSoundPlayer {
    private var activePlayer: MediaPlayer? = null

    fun play(context: Context, soundId: String?) {
        stop()
        val option = findSciFiSound(soundId)
        val appCtx = context.applicationContext
        runCatching {
            val player = MediaPlayer.create(
                appCtx,
                option.rawResId,
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .build(),
                0,
            ) ?: MediaPlayer.create(appCtx, option.rawResId)

            activePlayer = player?.apply {
                setOnCompletionListener { mp ->
                    runCatching { mp.release() }
                    if (activePlayer === mp) {
                        activePlayer = null
                    }
                }
                start()
            }
        }
    }

    fun stop() {
        runCatching {
            activePlayer?.let { mp ->
                if (mp.isPlaying) {
                    mp.stop()
                }
                mp.release()
            }
        }
        activePlayer = null
    }
}

/**
 * Plánovač časových upozornení na poznámky cez AlarmManager.
 */
object ReminderScheduler {
    const val EXTRA_NOTE_ID = "extra_note_id"
    const val EXTRA_NOTE_TITLE = "extra_note_title"
    const val EXTRA_NOTE_CONTENT = "extra_note_content"
    const val EXTRA_SOUND_ID = "extra_sound_id"

    fun scheduleNoteReminder(
        context: Context,
        noteId: Int,
        title: String,
        content: String,
        triggerAtMillis: Long,
        soundId: String,
    ) {
        if (noteId <= 0 || triggerAtMillis <= System.currentTimeMillis()) return

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildPendingIntent(
            context = context,
            noteId = noteId,
            title = title,
            content = content,
            soundId = soundId,
        )

        val canUseExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        runCatching {
            if (canUseExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
            }
        }
    }

    fun cancelNoteReminder(context: Context, noteId: Int) {
        if (noteId <= 0) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            noteId,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun buildPendingIntent(
        context: Context,
        noteId: Int,
        title: String,
        content: String,
        soundId: String,
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_NOTE_ID, noteId)
            putExtra(EXTRA_NOTE_TITLE, title)
            putExtra(EXTRA_NOTE_CONTENT, content)
            putExtra(EXTRA_SOUND_ID, soundId)
        }
        return PendingIntent.getBroadcast(
            context,
            noteId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

/**
 * BroadcastReceiver, ktorý v naplánovanom čase prehrá zvolený sci-fi zvuk a zobrazí notifikáciu.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val noteId = intent.getIntExtra(ReminderScheduler.EXTRA_NOTE_ID, 0)
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_NOTE_TITLE).orEmpty()
            .ifBlank { context.getString(R.string.alert_reminder_title) }
        val content = intent.getStringExtra(ReminderScheduler.EXTRA_NOTE_CONTENT).orEmpty()
        val soundId = intent.getStringExtra(ReminderScheduler.EXTRA_SOUND_ID)

        // Prehrať zvolený sci-fi zvuk
        SciFiSoundPlayer.play(context, soundId)

        // Vytvoriť notifikačný kanál a odoslať notifikáciu, ak máme povolenie
        ensureNotificationChannel(context)
        val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        if (hasPermission) {
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPendingIntent = PendingIntent.getActivity(
                context,
                noteId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(content.ifBlank { findSciFiSound(soundId).name })
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(openPendingIntent)
                .build()

            runCatching {
                NotificationManagerCompat.from(context).notify(noteId.coerceAtLeast(1001), notification)
            }
        }
    }

    private fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.channel_reminder_name),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = context.getString(R.string.channel_reminder_desc)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    companion object {
        private const val CHANNEL_ID = "dark_planner_reminders"
    }
}
