package com.example.recuerdameahora.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.example.recuerdameahora.AlarmRingActivity
import com.example.recuerdameahora.data.AppDatabase
import com.example.recuerdameahora.data.SettingsDataStore
import com.example.recuerdameahora.data.TaskRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class AlarmService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var customUnlockWord: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        if (action == ACTION_STOP_ALARM) {
            stopAlarmAndService()
            return START_NOT_STICKY
        } else if (action == ACTION_MUTE_AUDIO) {
            try {
                mediaPlayer?.setVolume(0f, 0f)
            } catch (e: Exception) {
                e.printStackTrace()
            }
            return START_STICKY
        } else if (action == ACTION_UNMUTE_AUDIO) {
            try {
                mediaPlayer?.setVolume(1f, 1f)
            } catch (e: Exception) {
                e.printStackTrace()
            }
            return START_STICKY
        }

        customUnlockWord = intent?.getStringExtra(EXTRA_UNLOCK_WORD)

        startForegroundAlarmNotification()
        startAlarmAudioAndVibration()

        try {
            val ringIntent = Intent(this, AlarmRingActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                if (customUnlockWord != null) {
                    putExtra(EXTRA_UNLOCK_WORD, customUnlockWord)
                }
            }
            startActivity(ringIntent)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return START_STICKY
    }

    private fun startForegroundAlarmNotification() {
        val fullScreenIntent = Intent(this, AlarmRingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (customUnlockWord != null) {
                putExtra(EXTRA_UNLOCK_WORD, customUnlockWord)
            }
        }

        val pendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            0,
            fullScreenIntent,
            pendingIntentFlags
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("¡Alarma de Tareas Pendientes!")
            .setContentText("Toca para abrir la pantalla de desbloqueo.")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startAlarmAudioAndVibration() {
        try {
            val settings = SettingsDataStore(applicationContext)
            val database = AppDatabase.getDatabase(applicationContext)
            val repository = TaskRepository(database.taskDao(), settings)

            var alarmUri: android.net.Uri? = null
            runBlocking {
                try {
                    val savedUriStr = repository.alarmSoundUri.first()
                    if (savedUriStr.isNotBlank()) {
                        alarmUri = android.net.Uri.parse(savedUriStr)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            if (alarmUri == null) {
                alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            }
            if (alarmUri == null) {
                alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            }
            if (alarmUri == null) {
                alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            }

            if (mediaPlayer == null) {
                mediaPlayer = MediaPlayer().apply {
                    setDataSource(applicationContext, alarmUri!!)
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    isLooping = true
                    prepare()
                    start()
                }
            } else if (mediaPlayer?.isPlaying == false) {
                mediaPlayer?.start()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            if (vibrator == null) {
                vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                    vibratorManager.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                }

                val pattern = longArrayOf(0, 1000, 1000)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(
                        VibrationEffect.createWaveform(pattern, 0)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(pattern, 0)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun stopAlarmAndService() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.stop()
                }
                it.release()
            }
            mediaPlayer = null
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            vibrator?.cancel()
            vibrator = null
        } catch (e: Exception) {
            e.printStackTrace()
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }

        stopSelf()
    }

    override fun onDestroy() {
        stopAlarmAndService()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Canal de Alarma Estricta",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificaciones para alarmas de tareas pendientes"
                setBypassDnd(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }

            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "strict_alarm_channel"
        const val NOTIFICATION_ID = 9999
        const val ACTION_START_ALARM = "com.example.recuerdameahora.START_ALARM"
        const val ACTION_STOP_ALARM = "com.example.recuerdameahora.STOP_ALARM"
        const val ACTION_MUTE_AUDIO = "com.example.recuerdameahora.MUTE_AUDIO"
        const val ACTION_UNMUTE_AUDIO = "com.example.recuerdameahora.UNMUTE_AUDIO"
        const val EXTRA_UNLOCK_WORD = "extra_unlock_word"
        const val EXTRA_TASK_ID = "extra_task_id"
    }
}
