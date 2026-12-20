package com.example.mistri.core

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.mistri.MainActivity
import com.example.mistri.R
import com.example.mistri.i18n.S
import com.example.mistri.i18n.Settings
import com.example.mistri.i18n.t

/** Keeps watching the machine when the screen is off. */
class MonitorService : Service() {
    private var wake: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            Engine.stopListening()
            Owner.stopBattery(this)
            stopSelf()
            return START_NOT_STICKY
        }
        Owner.init(this)
        createChannels(this)
        val note = watchingNotification(this)
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else startForeground(1, note)
        wake = (getSystemService(POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "mistri:watch").apply { acquire(12 * 60 * 60 * 1000L) }
        Engine.onEvent = { event, fault -> notifyEvent(this, event, fault) }
        Engine.startListening()
        Owner.watchBattery(this)
        return START_STICKY
    }

    override fun onDestroy() {
        wake?.takeIf { it.isHeld }?.release()
        Engine.onEvent = null
        Owner.stopBattery(this)
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.example.mistri.STOP"
        private const val CH_WATCH = "watch"
        private const val CH_ALERT = "alerts"

        fun start(context: Context) =
            ContextCompat.startForegroundService(context, Intent(context, MonitorService::class.java))

        fun stop(context: Context) {
            context.startService(Intent(context, MonitorService::class.java).setAction(ACTION_STOP))
        }

        private fun createChannels(c: Context) {
            if (Build.VERSION.SDK_INT < 26) return
            val nm = c.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(CH_WATCH, "Watching", NotificationManager.IMPORTANCE_LOW))
            nm.createNotificationChannel(NotificationChannel(CH_ALERT, "Alerts", NotificationManager.IMPORTANCE_HIGH))
        }

        private fun openApp(c: Context) = PendingIntent.getActivity(
            c, 0, Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        private fun watchingNotification(c: Context): Notification {
            val lang = Settings.lang
            val stop = PendingIntent.getService(
                c, 1, Intent(c, MonitorService::class.java).setAction(ACTION_STOP),
                PendingIntent.FLAG_IMMUTABLE,
            )
            return NotificationCompat.Builder(c, CH_WATCH)
                .setSmallIcon(R.drawable.ic_watch)
                .setContentTitle(t(lang, S.WATCHING_TITLE).format(Engine.machineName(Engine.selectedId)))
                .setContentText(t(lang, S.WATCHING_BODY))
                .setOngoing(true).setOnlyAlertOnce(true).setContentIntent(openApp(c))
                .addAction(0, t(lang, S.STOP_WATCHING), stop).build()
        }

        @android.annotation.SuppressLint("MissingPermission") // wrapped in runCatching; notifications are optional
        private fun notifyEvent(c: Context, event: Event, fault: Fault?) {
            if (event != Event.ALERT && event != Event.MOVED) return
            val lang = Settings.lang
            val title = t(lang, if (event == Event.ALERT) S.ALERT_TITLE else S.MOVED_TITLE)
            val body = if (event == Event.ALERT) {
                fault?.let { t(lang, faultKey(it)) } ?: t(lang, S.ALERT_BODY)
            } else t(lang, S.STATUS_MOVED_HELP)
            val n = NotificationCompat.Builder(c, CH_ALERT)
                .setSmallIcon(R.drawable.ic_watch)
                .setContentTitle("$title · ${Engine.machineName(Engine.selectedId)}")
                .setContentText(body).setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH).setCategory(NotificationCompat.CATEGORY_ALARM)
                .setContentIntent(openApp(c)).setAutoCancel(true).build()
            runCatching { NotificationManagerCompat.from(c).notify(2, n) }
        }
    }
}

fun faultKey(f: Fault) = when (f) {
    Fault.IMBALANCE -> S.FAULT_IMBALANCE
    Fault.LOOSENESS -> S.FAULT_LOOSENESS
    Fault.MISALIGNMENT -> S.FAULT_MISALIGNMENT
}
