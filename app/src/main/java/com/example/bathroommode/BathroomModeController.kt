package com.example.bathroommode

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.provider.Settings

data class ModeSettings(
    val muteMedia: Boolean = true,
    val muteNotifications: Boolean = true,
    val enableDnd: Boolean = true,
    val defaultMinutes: Int = 10
)

class BathroomModeController(private val context: Context) {

    private val audioManager: AudioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val notificationManager: NotificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private var savedMediaVolume: Int? = null
    private var savedNotificationVolume: Int? = null
    private var savedRingerMode: Int? = null
    private var savedInterruptionFilter: Int? = null
    private var audioFocusRequest: AudioFocusRequest? = null

    fun hasDndPermission(): Boolean {
        return notificationManager.isNotificationPolicyAccessGranted
    }

    fun openDndSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun activate(settings: ModeSettings) {
        if (savedMediaVolume == null) {
            savedMediaVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        }
        if (savedNotificationVolume == null) {
            savedNotificationVolume = audioManager.getStreamVolume(AudioManager.STREAM_NOTIFICATION)
        }
        if (savedRingerMode == null) {
            savedRingerMode = audioManager.ringerMode
        }
        if (savedInterruptionFilter == null && hasDndPermission()) {
            savedInterruptionFilter = notificationManager.currentInterruptionFilter
        }

        if (settings.muteMedia) {
            requestAudioFocusToPauseMedia()
            setStreamMutedSafe(AudioManager.STREAM_MUSIC)
        }

        if (settings.muteNotifications) {
            setStreamMutedSafe(AudioManager.STREAM_NOTIFICATION)
            if (hasDndPermission()) {
                try {
                    audioManager.ringerMode = AudioManager.RINGER_MODE_SILENT
                } catch (_: SecurityException) {
                }
            }
        }

        if (settings.enableDnd && hasDndPermission()) {
            try {
                // وضع الأولويات يحافظ على تنبيهات الطوارئ المسموحة في النظام
                notificationManager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
            } catch (_: SecurityException) {
            }
        }
    }

    fun deactivate() {
        releaseAudioFocus()

        savedMediaVolume?.let { vol ->
            setStreamVolumeSafe(AudioManager.STREAM_MUSIC, vol)
        }
        savedNotificationVolume?.let { vol ->
            setStreamVolumeSafe(AudioManager.STREAM_NOTIFICATION, vol)
        }
        savedRingerMode?.let { mode ->
            if (hasDndPermission()) {
                try {
                    audioManager.ringerMode = mode
                } catch (_: SecurityException) {
                }
            }
        }
        savedInterruptionFilter?.let { filter ->
            if (hasDndPermission()) {
                try {
                    notificationManager.setInterruptionFilter(filter)
                } catch (_: SecurityException) {
                }
            }
        }

        savedMediaVolume = null
        savedNotificationVolume = null
        savedRingerMode = null
        savedInterruptionFilter = null
    }

    private fun requestAudioFocusToPauseMedia() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()

            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(attrs)
                .setAcceptsDelayedFocusGain(false)
                .setOnAudioFocusChangeListener { }
                .build()

            audioFocusRequest = request
            audioManager.requestAudioFocus(request)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                null,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            )
        }
    }

    private fun releaseAudioFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let {
                audioManager.abandonAudioFocusRequest(it)
            }
            audioFocusRequest = null
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(null)
        }
    }

    private fun setStreamMutedSafe(streamType: Int) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                audioManager.adjustStreamVolume(
                    streamType,
                    AudioManager.ADJUST_MUTE,
                    0
                )
            } else {
                @Suppress("DEPRECATION")
                audioManager.setStreamMute(streamType, true)
            }
        } catch (_: SecurityException) {
        }
    }

    private fun setStreamVolumeSafe(streamType: Int, targetVolume: Int) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                audioManager.adjustStreamVolume(
                    streamType,
                    AudioManager.ADJUST_UNMUTE,
                    0
                )
            } else {
                @Suppress("DEPRECATION")
                audioManager.setStreamMute(streamType, false)
            }
            val maxVol = audioManager.getStreamMaxVolume(streamType)
            val clamped = targetVolume.coerceIn(0, maxVol)
            audioManager.setStreamVolume(streamType, clamped, 0)
        } catch (_: SecurityException) {
        }
    }
}
