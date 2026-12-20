package com.example.mistri.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.PrecisionManufacturing
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mistri.core.AlertRecord
import com.example.mistri.core.DRIFT_MIN_DAYS
import com.example.mistri.core.Engine
import com.example.mistri.core.Fault
import com.example.mistri.core.Owner
import com.example.mistri.core.MonitorService
import com.example.mistri.core.Status
import com.example.mistri.core.Verdict
import com.example.mistri.core.faultKey
import com.example.mistri.core.tally
import com.example.mistri.i18n.Lang
import com.example.mistri.i18n.S
import com.example.mistri.i18n.t
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.max
import kotlin.math.sqrt

private fun statusLabel(s: Status) = when (s) {
    Status.NO_BASELINE -> S.STATUS_NO_BASELINE
    Status.LEARNING -> S.STATUS_LEARNING
    Status.NORMAL -> S.STATUS_NORMAL
    Status.CHECKING -> S.STATUS_CHECKING
    Status.ALERT -> S.STATUS_ALERT
    Status.STOPPED -> S.STATUS_STOPPED
    Status.MOVED -> S.STATUS_MOVED
}

private fun statusHelp(s: Status) = when (s) {
    Status.NO_BASELINE -> S.STATUS_NO_BASELINE_HELP
    Status.LEARNING -> S.STATUS_LEARNING_HELP
    Status.NORMAL -> S.STATUS_NORMAL_HELP
    Status.CHECKING -> S.STATUS_CHECKING_HELP
    Status.ALERT -> S.STATUS_ALERT_HELP
    Status.STOPPED -> S.STATUS_STOPPED_HELP
    Status.MOVED -> S.STATUS_MOVED_HELP
}

private val fieldColors @Composable get() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Palette.Yellow, unfocusedBorderColor = Palette.Line,
    focusedLabelColor = Palette.Ink, cursorColor = Palette.Ink,
    focusedContainerColor = Palette.Card, unfocusedContainerColor = Palette.Card,
)

// ---------------------------------------------------------------------------------------------
// Watch
// ---------------------------------------------------------------------------------------------

/** Big glowing orb in the middle of the Watch screen; it is also a button when there is something to start. */
@Composable
private fun StatusOrb(status: Status, color: Color, secondsLeft: Int, onTap: (() -> Unit)?) {
    val wave by rememberInfiniteTransition(label = "orb").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "wave",
    )
    val progress by animateFloatAsState(1f - secondsLeft / 30f, tween(1000), label = "progress")
    val onColor = if (status == Status.NO_BASELINE) Palette.Ink else Color.White
    Box(Modifier.size(270.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            drawCircle(color.copy(alpha = 0.12f), r * (0.90f + 0.10f * wave))
            drawCircle(color.copy(alpha = 0.28f), r * 0.80f)
            if (status == Status.LEARNING) {
                val inset = r * 0.20f + 4.dp.toPx()
                drawArc(
                    color, -90f, 360f * progress, false, Offset(inset, inset),
                    Size(size.width - inset * 2, size.height - inset * 2), style = Stroke(8.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            drawCircle(
                Brush.radialGradient(listOf(lerp(color, Color.White, 0.12f), color), center, r * 0.68f),
                r * 0.68f,
            )
        }
        Box(
            Modifier.size(184.dp).clip(CircleShape)
                .then(if (onTap != null) Modifier.clickable(onClick = onTap) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            if (status == Status.LEARNING) {
                Text("$secondsLeft", color = onColor, fontSize = 74.sp, fontWeight = FontWeight.Black)
            } else {
                val icon: ImageVector = when (status) {
                    Status.NO_BASELINE -> Icons.Rounded.PlayArrow
                    Status.NORMAL -> Icons.Rounded.Check
                    Status.CHECKING -> Icons.Rounded.Search
                    Status.ALERT -> Icons.Rounded.Warning
                    Status.STOPPED -> Icons.Rounded.PowerSettingsNew
                    else -> Icons.Rounded.OpenWith
                }
                Icon(icon, null, tint = onColor, modifier = Modifier.size(if (status == Status.NO_BASELINE) 110.dp else 88.dp))
            }
        }
    }
}

@Composable
private fun StepsCard(lang: Lang) {
    Card(padding = 20) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            listOf(S.STEP_1, S.STEP_2, S.STEP_3).forEachIndexed { i, key ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(34.dp).clip(CircleShape).background(Palette.Yellow), contentAlignment = Alignment.Center) {
                        Text("${i + 1}", color = Palette.Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(14.dp))
                    Text(t(lang, key), color = Palette.Ink, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(Palette.Soft).padding(horizontal = 10.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, color = Palette.Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Text(label, color = Palette.Muted, fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun SpectrumChart(live: FloatArray?, base: FloatArray?, hzPerBin: Float, color: Color) {
    Canvas(Modifier.fillMaxWidth().height(96.dp)) {
        if (live == null || hzPerBin <= 0f) return@Canvas
        val bins = ((60f / hzPerBin).toInt()).coerceIn(8, live.size)
        fun v(a: FloatArray, i: Int) = sqrt(a[i].coerceAtLeast(0f))
        var peak = 1e-6f
        for (i in 1 until bins) { peak = max(peak, v(live, i)); if (base != null) peak = max(peak, v(base, i)) }
        val bw = size.width / bins
        for (i in 1 until bins) {
            val h = size.height * (v(live, i) / peak)
            drawRoundRect(
                color.copy(alpha = 0.85f), Offset(i * bw + bw * 0.18f, size.height - h),
                Size(bw * 0.64f, h.coerceAtLeast(2f)), CornerRadius(bw * 0.3f),
            )
        }
        if (base != null) {
            val path = Path()
            for (i in 1 until bins) {
                val x = i * bw + bw / 2f; val y = size.height * (1f - v(base, i) / peak)
                if (i == 1) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, Palette.Ink.copy(alpha = 0.7f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

/** Status colour, animated, so the Watch screen background can follow it. */
@Composable
fun animatedStatusColor(): Color = animateColorAsState(statusColor(Engine.status), tween(500), label = "status").value

@Composable
fun WatchScreen(lang: Lang, onOwner: () -> Unit, onMechanic: (Fault?) -> Unit) {
    val context = LocalContext.current
    val status = Engine.status
    val live = Engine.live
    val color = animatedStatusColor()
    val learning = status == Status.LEARNING
    val learned = Engine.selected.learned != null
    var details by rememberSaveable { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    val issue = recentIssue()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            Modifier.clip(RoundedCornerShape(50)).background(Palette.Card).border(1.5.dp, Palette.Line, RoundedCornerShape(50))
                .clickable { renaming = true }.padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.PrecisionManufacturing, null, tint = Palette.Ink, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(Engine.selected.name, color = Palette.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Rounded.Edit, null, tint = Palette.Muted, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.height(10.dp))

        val tap: (() -> Unit)? = when {
            !Engine.hasAccelerometer || learning -> null
            status == Status.NO_BASELINE || !learned -> { { Engine.startLearning() } }
            !Engine.listening -> { { MonitorService.start(context) } }
            else -> null
        }
        StatusOrb(status, color, Engine.secondsLeft, tap)

        Spacer(Modifier.height(8.dp))
        Text(
            t(lang, statusLabel(status)), color = Palette.Ink, fontSize = 32.sp, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center, lineHeight = 36.sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            t(lang, statusHelp(status)), color = Palette.Ink.copy(alpha = 0.78f), fontSize = 17.sp, fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center, lineHeight = 23.sp, modifier = Modifier.padding(horizontal = 6.dp),
        )
        Engine.fault?.let {
            Spacer(Modifier.height(12.dp))
            Text(
                t(lang, faultKey(it)), color = Palette.Red, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(Palette.Red.copy(alpha = 0.10f)).padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        if (!Engine.hasAccelerometer) {
            Spacer(Modifier.height(10.dp))
            Text(t(lang, S.NO_ACCEL), color = Palette.Amber, fontSize = 15.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
        }

        if (!learned && !learning) {
            Spacer(Modifier.height(18.dp))
            Text(t(lang, S.STEPS_TITLE), color = Palette.Ink.copy(alpha = 0.78f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            StepsCard(lang)
        }

        Engine.drift?.takeIf { it.days >= DRIFT_MIN_DAYS && it.percentPer30Days >= 8f }?.let { d ->
            Spacer(Modifier.height(14.dp))
            Card {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.TrendingUp, null, tint = Palette.Amber)
                    Spacer(Modifier.width(12.dp))
                    Text(t(lang, S.DRIFT_TEXT).format("%.0f".format(d.percentPer30Days), d.days), color = Palette.Ink, fontSize = 15.sp, lineHeight = 21.sp)
                }
            }
        }

        if (issue != null) {
            Spacer(Modifier.height(18.dp))
            MechanicButton(t(lang, S.FIND_MECHANIC)) { onMechanic(issue.fault) }
        }

        Spacer(Modifier.height(20.dp))
        if (!learned) {
            PrimaryButton(t(lang, S.BTN_LEARN), { Engine.startLearning() }, enabled = Engine.hasAccelerometer && !learning)
        } else {
            if (Engine.listening && !learning) {
                SecondaryButton(t(lang, S.BTN_STOP), { MonitorService.stop(context) })
            } else {
                PrimaryButton(t(lang, S.BTN_START), { MonitorService.start(context) }, enabled = Engine.hasAccelerometer && !learning)
            }
            Spacer(Modifier.height(12.dp))
            SecondaryButton(t(lang, S.BTN_RELEARN), { Engine.startLearning() }, enabled = Engine.hasAccelerometer && !learning)
        }
        Spacer(Modifier.height(12.dp))
        SecondaryButton(t(lang, S.OWNER_BUTTON), onOwner, icon = Icons.Rounded.Sms)
        Owner.number?.let {
            Text(t(lang, S.OWNER_SAVED).format(it), color = Palette.Muted, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 6.dp))
        }

        Spacer(Modifier.height(14.dp))
        Text(
            t(lang, if (details) S.HIDE_DETAILS else S.SHOW_DETAILS), color = Palette.Muted, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clip(RoundedCornerShape(50)).clickable { details = !details }.padding(horizontal = 16.dp, vertical = 10.dp),
        )
        AnimatedVisibility(details) {
            Column(Modifier.padding(top = 6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val ready = live != null && status != Status.LEARNING && status != Status.NO_BASELINE
                    Stat(t(lang, S.CHANGE), if (ready) "%.1f×".format(Engine.ratio) else "–", Modifier.weight(1f))
                    Stat(t(lang, S.PEAK), if (live != null) "%.0f Hz".format(live.peakHz) else "–", Modifier.weight(1f))
                    Stat(t(lang, S.SAMPLE_RATE), if (Engine.sampleRate > 0f) "%.0f Hz".format(Engine.sampleRate) else "–", Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                Card {
                    Column {
                        Text(t(lang, S.LIVE_VIBRATION), color = Palette.Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(10.dp))
                        SpectrumChart(live?.spectrum, Engine.baseline?.spectrum, live?.hzPerBin ?: 0f, color)
                        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("0 Hz", color = Palette.Muted, fontSize = 11.sp)
                            Text("60 Hz", color = Palette.Muted, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
    if (renaming) {
        NameDialog(lang, Engine.selected.name, t(lang, S.RENAME_MACHINE), { renaming = false }) {
            Engine.renameMachine(Engine.selectedId, it); renaming = false
        }
    }
}

/** The latest problem worth showing mechanics for: the live alert, or an alert in the last 24 hours not marked false. */
data class Issue(val fault: Fault?)

@Composable
fun recentIssue(): Issue? {
    if (Engine.status == Status.ALERT) return Issue(Engine.fault)
    val last = Engine.history.maxByOrNull { it.time } ?: return null
    val fresh = System.currentTimeMillis() - last.time < 24 * 60 * 60 * 1000L
    return if (fresh && last.verdict != Verdict.FALSE_ALARM) Issue(last.fault) else null
}

@Composable
fun MechanicButton(text: String, onClick: () -> Unit) {
    androidx.compose.material3.Button(
        onClick = onClick, shape = RoundedCornerShape(50),
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Palette.Red, contentColor = Color.White),
        modifier = Modifier.fillMaxWidth().height(62.dp),
    ) {
        Icon(Icons.Rounded.Build, null, Modifier.size(22.dp)); Spacer(Modifier.width(8.dp))
        Text(text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun NameDialog(lang: Lang, initial: String, title: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = Palette.Card, shape = CardShape,
        title = { Text(title, color = Palette.Ink, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                text, { text = it }, singleLine = true, label = { Text(t(lang, S.MACHINE_NAME)) },
                shape = RoundedCornerShape(18.dp), colors = fieldColors,
            )
        },
        confirmButton = { TextButton(onClick = { onSave(text) }) { Text(t(lang, S.SAVE), color = Palette.Ink, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t(lang, S.CANCEL), color = Palette.Muted) } },
    )
}

// ---------------------------------------------------------------------------------------------
// History
// ---------------------------------------------------------------------------------------------

@Composable
fun HistoryScreen(lang: Lang, onMechanic: (Fault?) -> Unit) {
    val items = Engine.history.sortedByDescending { it.time }
    val tally = items.tally()
    val fmt = remember(lang) { SimpleDateFormat("d MMM, h:mm a", lang.locale) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)) {
        PageTitle(t(lang, S.HISTORY_TITLE))
        if (items.isEmpty()) {
            Spacer(Modifier.height(60.dp))
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(110.dp).clip(CircleShape).background(Palette.Green.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = Palette.Green, modifier = Modifier.size(64.dp))
                }
                Spacer(Modifier.height(16.dp))
                Text(t(lang, S.NO_ALERTS), color = Palette.Ink.copy(alpha = 0.75f), fontSize = 17.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
            }
        } else {
            Text(t(lang, S.SUMMARY).format(tally.alerts, tally.real, tally.falseAlarms), color = Palette.Muted, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(16.dp))
            items.forEach { a -> AlertCard(a, lang, fmt, onMechanic) }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun AlertCard(a: AlertRecord, lang: Lang, fmt: SimpleDateFormat, onMechanic: (Fault?) -> Unit) {
    Card(Modifier.padding(bottom = 12.dp)) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(34.dp).clip(CircleShape).background(Palette.Red.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Warning, null, tint = Palette.Red, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(Engine.machineName(a.machineId).ifBlank { "–" }, color = Palette.Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(fmt.format(Date(a.time)), color = Palette.Muted, fontSize = 13.sp)
            }
            Spacer(Modifier.height(8.dp))
            Text(a.fault?.let { t(lang, faultKey(it)) } ?: t(lang, S.ALERT_BODY), color = Palette.Ink, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text("%.1f× · %.0f Hz".format(a.strengthRatio, a.peakHz), color = Palette.Muted, fontSize = 13.sp)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VerdictButton(t(lang, S.MARK_REAL), a.verdict == Verdict.REAL, Palette.Red) {
                    Engine.mark(a.id, if (a.verdict == Verdict.REAL) null else Verdict.REAL)
                }
                VerdictButton(t(lang, S.MARK_FALSE), a.verdict == Verdict.FALSE_ALARM, Palette.Green) {
                    Engine.mark(a.id, if (a.verdict == Verdict.FALSE_ALARM) null else Verdict.FALSE_ALARM)
                }
            }
            if (a.verdict != Verdict.FALSE_ALARM) {
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(Palette.Red.copy(alpha = 0.10f))
                        .clickable { onMechanic(a.fault) }.padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Build, null, tint = Palette.Red, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
                    Text(t(lang, S.FIND_MECHANIC), color = Palette.Red, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun VerdictButton(label: String, on: Boolean, color: Color, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(50))
            .background(if (on) color else Palette.Card)
            .border(1.5.dp, if (on) color else Palette.Line, RoundedCornerShape(50))
            .clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 9.dp),
    ) { Text(label, color = if (on) Color.White else Palette.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
}

// ---------------------------------------------------------------------------------------------
// Help
// ---------------------------------------------------------------------------------------------

@Composable
fun HelpScreen(lang: Lang) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)) {
        PageTitle(t(lang, S.HELP_TITLE))
        Spacer(Modifier.height(14.dp))
        listOf(S.HELP_1, S.HELP_2, S.HELP_3, S.HELP_4).forEach {
            Card(Modifier.padding(bottom = 12.dp)) { Text(t(lang, it), color = Palette.Ink, fontSize = 16.sp, lineHeight = 23.sp, fontWeight = FontWeight.Medium) }
        }
        Spacer(Modifier.height(24.dp))
    }
}
