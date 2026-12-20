package com.example.mistri.core

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import android.telephony.SmsManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.example.mistri.i18n.S
import com.example.mistri.i18n.Settings
import com.example.mistri.i18n.t

enum class Sms { PROBLEM, BATTERY, TEST }

/**
 * When to text the owner (same rules as Mistri v1): a problem must last [holdMs] before an SMS,
 * then no more than one every [gapMs]; a failed send may retry after [retryMs]. Battery: one SMS
 * when it drops to 20% or below while not charging, re-armed once charging or back at 30%.
 */
class OwnerGate(private val holdMs: Long = 10_000, private val gapMs: Long = 30 * 60_000L, private val retryMs: Long = 60_000) {
    private var since: Long? = null
    private var sent = false
    private var nextAllowed = Long.MIN_VALUE
    private var batterySent = false

    fun problem(alerting: Boolean, now: Long): Boolean {
        if (!alerting) { since = null; sent = false; return false }
        val start = since ?: now.also { since = it }
        if (sent || now - start < holdMs || now < nextAllowed) return false
        sent = true; nextAllowed = now + gapMs
        return true
    }

    fun problemFailed(now: Long) { sent = false; nextAllowed = now + retryMs }

    fun battery(percent: Int, charging: Boolean): Boolean {
        if (charging || percent >= 30) batterySent = false
        if (charging || percent > 20 || batterySent) return false
        batterySent = true
        return true
    }

    fun batteryFailed() { batterySent = false }
}

/** Keeps the owner's number and sends SMS alerts from this phone's SIM. */
object Owner {
    private const val PREFS = "owner"
    private const val KEY = "number"
    private const val SENT_ACTION = "com.example.mistri.SMS_SENT"

    private lateinit var app: Context
    private val gate = OwnerGate()
    private var smsId = 0
    private var batteryReceiver: BroadcastReceiver? = null

    var number by mutableStateOf<String?>(null); private set
    /** Last SMS state shown on the owner screen. */
    var note by mutableStateOf<S?>(null); private set

    fun init(context: Context) {
        if (::app.isInitialized) return
        app = context.applicationContext
        number = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                val ok = resultCode == Activity.RESULT_OK
                note = if (ok) S.SMS_SENT else S.SMS_FAILED
                if (!ok) when (i.getStringExtra("kind")) {
                    Sms.PROBLEM.name -> gate.problemFailed(System.currentTimeMillis())
                    Sms.BATTERY.name -> gate.batteryFailed()
                }
            }
        }
        ContextCompat.registerReceiver(app, receiver, IntentFilter(SENT_ACTION), ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    /** Strips spaces, dashes and brackets; returns null unless it looks like a 10–15 digit number. */
    fun cleanNumber(raw: String): String? {
        val s = raw.filterNot { it.isWhitespace() || it in "-()" }
        return s.takeIf { Regex("\\+?[0-9]{10,15}").matches(it) }
    }

    fun save(raw: String): Boolean {
        val n = cleanNumber(raw) ?: return false
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, n).apply()
        number = n; note = null
        return true
    }

    fun clear() {
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply()
        number = null; note = null
    }

    fun canSend(): Boolean =
        ContextCompat.checkSelfPermission(app, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED

    /** Called by the engine on every analysis window while watching. */
    fun onStatus(status: Status, fault: Fault?) {
        if (gate.problem(status == Status.ALERT, System.currentTimeMillis())) send(Sms.PROBLEM, fault = fault)
    }

    fun sendTest() = send(Sms.TEST)

    private fun send(kind: Sms, battery: Int = 0, fault: Fault? = null) {
        val to = number ?: return
        if (!canSend()) { note = S.SMS_NO_PERMISSION; if (kind == Sms.PROBLEM) gate.problemFailed(System.currentTimeMillis()); return }
        val lang = Settings.lang
        val text = when (kind) {
            Sms.PROBLEM -> t(lang, S.SMS_PROBLEM).format(fault?.let { t(lang, faultKey(it)) + "." } ?: "").replace("  ", " ")
            Sms.BATTERY -> t(lang, S.SMS_BATTERY).format(battery)
            Sms.TEST -> t(lang, S.SMS_TEST)
        }
        note = S.SMS_SENDING
        val id = ++smsId
        runCatching {
            val sms = if (Build.VERSION.SDK_INT >= 31) app.getSystemService(SmsManager::class.java) else @Suppress("DEPRECATION") SmsManager.getDefault()
            val parts = sms.divideMessage(text)
            val sent = ArrayList(parts.indices.map { i ->
                PendingIntent.getBroadcast(
                    app, id * 10 + i, Intent(SENT_ACTION).setPackage(app.packageName).putExtra("kind", kind.name),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            })
            sms.sendMultipartTextMessage(to, null, parts, sent, null)
        }.onFailure {
            note = S.SMS_FAILED
            if (kind == Sms.PROBLEM) gate.problemFailed(System.currentTimeMillis())
            if (kind == Sms.BATTERY) gate.batteryFailed()
        }
    }

    /** Low-battery SMS while the background watcher runs. */
    fun watchBattery(context: Context) {
        if (batteryReceiver != null) return
        val r = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                if (level < 0) return
                val pct = level * 100 / scale
                val plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
                if (gate.battery(pct, plugged)) send(Sms.BATTERY, battery = pct)
            }
        }
        batteryReceiver = r
        context.applicationContext.registerReceiver(r, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }

    fun stopBattery(context: Context) {
        batteryReceiver?.let { runCatching { context.applicationContext.unregisterReceiver(it) } }
        batteryReceiver = null
    }
}
