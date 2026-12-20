package com.example.mistri.ui

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import com.example.mistri.i18n.Lang
import com.example.mistri.i18n.S
import com.example.mistri.i18n.Settings
import com.example.mistri.i18n.t
import kotlin.math.roundToInt

/** Top-right button showing the current language; opens the reorderable language list. */
@Composable
fun LanguageButton() {
    var open by remember { mutableStateOf(false) }
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(Palette.Card)
            .border(1.5.dp, Palette.Line, RoundedCornerShape(50))
            .clickable { open = true }.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Language, null, tint = Palette.Ink, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(Settings.lang.short, color = Palette.Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
    if (open) LanguageDialog { open = false }
}

@Composable
private fun LanguageDialog(onDismiss: () -> Unit) {
    val order = Settings.order
    val lang = Settings.lang
    val rowH = 58.dp
    val rowPx = with(LocalDensity.current) { rowH.toPx() }
    var dragging by remember { mutableIntStateOf(-1) }
    var dragY by remember { mutableFloatStateOf(0f) }
    val target = if (dragging < 0) -1 else (dragging + dragY / rowPx).roundToInt().coerceIn(0, order.lastIndex)

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = Palette.Card) {
            Column(Modifier.padding(vertical = 18.dp)) {
                Text(t(lang, S.LANGUAGE), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Palette.Ink, modifier = Modifier.padding(horizontal = 22.dp))
                Spacer(Modifier.height(4.dp))
                Text(t(lang, S.LANG_HINT), fontSize = 13.sp, color = Palette.Muted, modifier = Modifier.padding(horizontal = 22.dp))
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().height(rowH * order.size)) {
                    order.forEachIndexed { i, l ->
                        val shift = when {
                            dragging < 0 || i == dragging -> 0
                            dragging < target && i in (dragging + 1)..target -> -1
                            dragging > target && i in target until dragging -> 1
                            else -> 0
                        }
                        val settled by animateIntAsState((shift * rowPx).roundToInt(), label = "shift")
                        val y = if (i == dragging) (dragY).roundToInt() else settled
                        LanguageRow(
                            lang = l, selected = l == lang, lifted = i == dragging,
                            modifier = Modifier.fillMaxWidth().height(rowH)
                                .offset { IntOffset(0, (i * rowPx).roundToInt() + y) }
                                .zIndex(if (i == dragging) 1f else 0f),
                            onPick = { Settings.select(l); onDismiss() },
                            onDragStart = { dragging = order.indexOf(l); dragY = 0f },
                            onDrag = { dragY += it },
                            onDragEnd = {
                                if (dragging >= 0) Settings.move(dragging, target)
                                dragging = -1; dragY = 0f
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageRow(
    lang: Lang, selected: Boolean, lifted: Boolean, modifier: Modifier,
    onPick: () -> Unit, onDragStart: () -> Unit, onDrag: (Float) -> Unit, onDragEnd: () -> Unit,
) {
    val start = rememberUpdatedState(onDragStart)
    val drag = rememberUpdatedState(onDrag)
    val end = rememberUpdatedState(onDragEnd)
    Row(
        modifier.padding(horizontal = 10.dp, vertical = 3.dp)
            .then(if (lifted) Modifier.shadow(8.dp, RoundedCornerShape(50)) else Modifier)
            .clip(RoundedCornerShape(50))
            .background(if (selected) Palette.Yellow.copy(alpha = 0.22f) else if (lifted) Palette.Soft else Color0)
            .clickable(onClick = onPick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(52.dp).pointerInput(lang) {
                detectDragGestures(
                    onDragStart = { start.value() },
                    onDrag = { change, amount -> change.consume(); drag.value(amount.y) },
                    onDragEnd = { end.value() },
                    onDragCancel = { end.value() },
                )
            },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.DragHandle, null, tint = Palette.Muted) }
        Text(lang.label, color = Palette.Ink, fontSize = 19.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, modifier = Modifier.weight(1f))
        if (selected) {
            Box(Modifier.size(30.dp).clip(CircleShape).background(Palette.Yellow), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Check, null, tint = Palette.Ink, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(14.dp))
        }
    }
}

private val Color0 = androidx.compose.ui.graphics.Color.Transparent
