package com.erickshaw.batteryopt.service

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
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.erickshaw.batteryopt.ERickshawApp
import com.erickshaw.batteryopt.MainActivity
import com.erickshaw.batteryopt.R
import com.erickshaw.batteryopt.core.BatteryCalculator
import com.erickshaw.batteryopt.core.ChargeTimerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Foreground countdown service that alerts the driver with sound + vibration
 * when the e-rickshaw battery reaches the target SOC% to prevent overcharging.
 */
class ChargeTimerService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var timerJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopTimerAndSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val minutes = intent.getIntExtra(EXTRA_MINUTES, 60).coerceAtLeast(1)
                val targetSoc = intent.getIntExtra(EXTRA_TARGET_SOC, 85)
                val cost = intent.getDoubleExtra(EXTRA_COST_INR, 0.0)
                startCountdown(minutes, targetSoc, cost)
                return START_STICKY
            }
            else -> return START_NOT_STICKY
        }
    }

    private fun startCountdown(minutes: Int, targetSoc: Int, estimatedCostInr: Double) {
        timerJob?.cancel()
        acquireWakeLock(minutes)

        val now = System.currentTimeMillis()
        val durationMs = minutes * 60_000L
        val endMs = now + durationMs
        val store = (application as ERickshawApp).store

        val initialNote = buildProgressNotification(
            remainingSec = durationMs / 1000L,
            targetSoc = targetSoc
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIF_PROGRESS_ID,
                initialNote,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIF_PROGRESS_ID, initialNote)
        }

        timerJob = scope.launch {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            while (isActive) {
                val remainingMs = (endMs - System.currentTimeMillis()).coerceAtLeast(0L)
                val remainingSec = remainingMs / 1000L

                store.updateTimerState(
                    ChargeTimerState(
                        isRunning = remainingSec > 0L,
                        startTimeMs = now,
                        endTimeMs = endMs,
                        remainingSeconds = remainingSec,
                        targetSoc = targetSoc,
                        estimatedCostInr = estimatedCostInr,
                        isComplete = remainingSec == 0L
                    )
                )

                if (remainingSec <= 0L) {
                    fireCompleteAlert(targetSoc)
                    releaseWakeLock()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    break
                }

                nm.notify(NOTIF_PROGRESS_ID, buildProgressNotification(remainingSec, targetSoc))
                delay(1000L)
            }
        }
    }

    private fun stopTimerAndSelf() {
        timerJob?.cancel()
        val store = (application as ERickshawApp).store
        store.updateTimerState(ChargeTimerState())
        releaseWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun fireCompleteAlert(targetSoc: Int) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val openPending = PendingIntent.getActivity(
            this,
            10,
            Intent(this, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val alert = NotificationCompat.Builder(this, CHANNEL_ALERT_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setContentTitle("Charging Complete — $targetSoc% Target!")
            .setContentText("Charger switch band karein / Unplug now to protect battery life.")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setSound(alarmSound)
            .setVibrate(longArrayOf(0, 500, 250, 500, 250, 700))
            .setContentIntent(openPending)
            .build()

        nm.notify(NOTIF_ALERT_ID, alert)
    }

    private fun buildProgressNotification(remainingSec: Long, targetSoc: Int): Notification {
        val openPending = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopPending = PendingIntent.getService(
            this,
            1,
            Intent(this, ChargeTimerService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_PROGRESS_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setContentTitle("Charging to $targetSoc% (Anti-Overcharge)")
            .setContentText("Time left: ${BatteryCalculator.formatCountdown(remainingSec)}")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPending)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop Timer", stopPending)
            .build()
    }

    private fun acquireWakeLock(minutes: Int) {
        releaseWakeLock()
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ERickshaw::ChargeTimerLock").apply {
                setReferenceCounted(false)
                acquire((minutes + 5) * 60_000L)
            }
        }
    }

    private fun releaseWakeLock() {
        runCatching { wakeLock?.let { if (it.isHeld) it.release() } }
        wakeLock = null
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val progressChannel = NotificationChannel(
                CHANNEL_PROGRESS_ID,
                getString(R.string.charge_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.charge_channel_desc)
            }

            val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val alertChannel = NotificationChannel(
                CHANNEL_ALERT_ID,
                getString(R.string.alert_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 250, 500, 250, 700)
                setSound(alarmSound, attrs)
            }

            nm.createNotificationChannel(progressChannel)
            nm.createNotificationChannel(alertChannel)
        }
    }

    override fun onDestroy() {
        timerJob?.cancel()
        scope.cancel()
        releaseWakeLock()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_PROGRESS_ID = "erickshaw_charge_progress"
        private const val CHANNEL_ALERT_ID = "erickshaw_charge_alert"
        private const val NOTIF_PROGRESS_ID = 5001
        private const val NOTIF_ALERT_ID = 5002

        const val ACTION_START = "com.erickshaw.batteryopt.START_TIMER"
        const val ACTION_STOP = "com.erickshaw.batteryopt.STOP_TIMER"
        const val EXTRA_MINUTES = "extra_minutes"
        const val EXTRA_TARGET_SOC = "extra_target_soc"
        const val EXTRA_COST_INR = "extra_cost_inr"

        fun start(context: Context, minutes: Int, targetSoc: Int, costInr: Double) {
            val intent = Intent(context, ChargeTimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_MINUTES, minutes)
                putExtra(EXTRA_TARGET_SOC, targetSoc)
                putExtra(EXTRA_COST_INR, costInr)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.startService(Intent(context, ChargeTimerService::class.java).apply { action = ACTION_STOP })
        }
    }
}
