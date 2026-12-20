package com.example.mistri.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mistri.i18n.S
import com.example.mistri.i18n.Settings
import com.example.mistri.i18n.t
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** An 8-tooth gear outline centred at (cx, cy), in pixels. */
private fun gearPath(cx: Float, cy: Float, rOuter: Float, rRoot: Float, teeth: Int = 8): Path {
    val p = Path()
    val step = 360f / teeth
    fun pt(deg: Float, r: Float): Offset {
        val a = Math.toRadians(deg.toDouble() - 90.0)
        return Offset(cx + r * cos(a).toFloat(), cy + r * sin(a).toFloat())
    }
    for (i in 0 until teeth) {
        val a = i * step
        val pts = listOf(
            pt(a - step * 0.30f, rRoot), pt(a - step * 0.17f, rOuter),
            pt(a + step * 0.17f, rOuter), pt(a + step * 0.30f, rRoot), pt(a + step * 0.5f, rRoot),
        )
        pts.forEachIndexed { j, o -> if (i == 0 && j == 0) p.moveTo(o.x, o.y) else p.lineTo(o.x, o.y) }
    }
    p.close()
    return p
}

/**
 * The Mistri mark: a dark gear on a yellow tile with a heartbeat line through it.
 * [draw] (0..1) draws the pulse line on, [spin] (0..1) turns the gear into place,
 * [ping] (0..1) sends a ring out from the centre.
 */
@Composable
fun MistriMark(
    modifier: Modifier = Modifier, draw: Float = 1f, ping: Float = 0f, spin: Float = 1f, badge: Boolean = true,
) {
    Canvas(modifier) {
        val s = size.minDimension / 100f
        val c = Offset(50f * s, 50f * s)
        if (badge) {
            drawRoundRect(
                brush = Brush.linearGradient(
                    listOf(Palette.Yellow, Palette.YellowDeep), start = Offset.Zero, end = Offset(size.width, size.height),
                ),
                cornerRadius = CornerRadius(24f * s, 24f * s),
            )
        }
        val hole = if (badge) Palette.Yellow else Palette.Bg
        rotate(degrees = (1f - spin.coerceIn(0f, 1f)) * -120f, pivot = c) {
            drawPath(gearPath(c.x, c.y, 37f * s, 29f * s), Palette.Ink)
        }
        drawCircle(hole, 19f * s, c)

        val pulse = Path().apply {
            moveTo(27f * s, 50f * s); lineTo(39f * s, 50f * s); lineTo(44f * s, 38f * s)
            lineTo(52f * s, 63f * s); lineTo(57f * s, 45f * s); lineTo(61f * s, 50f * s); lineTo(73f * s, 50f * s)
        }
        val measure = PathMeasure().apply { setPath(pulse, false) }
        val part = Path()
        measure.getSegment(0f, measure.length * draw.coerceIn(0f, 1f), part, true)
        drawPath(part, Palette.Ink, style = Stroke(5.5f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))

        if (ping > 0f && ping < 1f) {
            drawCircle(
                Palette.Ink.copy(alpha = (1f - ping) * 0.45f),
                radius = (20f + 30f * ping) * s, center = c, style = Stroke(2.2f * s),
            )
        }
    }
}

/** Opening animation: the tile pops in, the gear spins into place, the pulse draws, a ring pings, the name fades in. */
@Composable
fun SplashScreen(onDone: () -> Unit) {
    val pop = remember { Animatable(0.6f) }
    val spin = remember { Animatable(0f) }
    val draw = remember { Animatable(0f) }
    val ping = remember { Animatable(0f) }
    val text = remember { Animatable(0f) }
    val lang = Settings.lang

    LaunchedEffect(Unit) {
        coroutineScope {
            launch { pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow)) }
            launch { spin.animateTo(1f, tween(900, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))) }
            launch { delay(450); draw.animateTo(1f, tween(750, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f))) }
            launch { delay(1150); ping.animateTo(1f, tween(800)) }
            launch { delay(900); text.animateTo(1f, tween(600)) }
        }
        delay(350)
        onDone()
    }

    Box(
        Modifier.fillMaxSize().background(
            Brush.radialGradient(listOf(Palette.Yellow.copy(alpha = 0.28f), Palette.Bg)),
        ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            MistriMark(Modifier.size(128.dp).scale(pop.value), draw = draw.value, ping = ping.value, spin = spin.value)
            Spacer(Modifier.height(26.dp))
            Text(
                "Mistri", color = Palette.Ink, fontSize = 40.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.alpha(text.value).graphicsLayer { translationY = (1f - text.value) * 18f },
            )
            Spacer(Modifier.height(4.dp))
            Text(t(lang, S.APP_TAGLINE), color = Palette.Muted, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.alpha(text.value))
        }
    }
}
