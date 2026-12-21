package com.example.mistri.core

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max

private fun bandPower(a: Analysis, hz: Float): Float {
    if (hz <= 0f) return 0f
    val tol = max(a.hzPerBin * 1.5f, 0.08f * hz)
    var p = 0f
    for (i in a.spectrum.indices) if (abs(i * a.hzPerBin - hz) <= tol) p += a.spectrum[i]
    return p
}

/** Power that is not at the running speed or its first harmonics. */
private fun otherPower(a: Analysis, known: List<Float>): Float {
    var p = 0f
    for (i in a.spectrum.indices) {
        val hz = i * a.hzPerBin
        if (hz < 3f) continue
        if (known.none { abs(hz - it) <= max(a.hzPerBin * 1.5f, it * 0.08f) }) p += a.spectrum[i]
    }
    return p
}

private fun ratio(floor: Float, live: Float, healthy: Float) = (live + floor) / (healthy + floor)

/**
 * Guess what is wrong from where the extra vibration appeared:
 * at the running speed -> imbalance, at 2x -> misalignment, at 3x or scattered -> looseness.
 */
fun classify(healthy: Analysis, live: Analysis, change: Float, runningHz: Float? = null): Fault? {
    val nyquist = live.hzPerBin * live.spectrum.size
    val fundamental = when {
        runningHz != null && runningHz >= 3f && runningHz < nyquist -> runningHz
        // the strongest vibration moved to 2x or 3x the healthy speed: the machine still runs at the healthy speed
        healthy.peakHz >= 3f && (2..3).any { k ->
            abs(live.peakHz - k * healthy.peakHz) <= max(live.hzPerBin * 1.5f, healthy.peakHz * 0.08f)
        } -> healthy.peakHz
        else -> live.peakHz
    }
    if (fundamental < 3f) return null
    val floor = max(healthy.spectrum.sum() * 0.001f, 1e-9f)
    val h2 = 2f * fundamental
    val h3 = 3f * fundamental
    val harmonics = listOf(h2, h3)
    val r1 = ratio(floor, bandPower(live, fundamental), bandPower(healthy, fundamental))
    val r2 = ratio(floor, bandPower(live, h2), bandPower(healthy, h2))
    val r3 = ratio(floor, bandPower(live, h3), bandPower(healthy, h3))
    val rHarm = ratio(floor, harmonics.sumOf { bandPower(live, it).toDouble() }.toFloat(),
        harmonics.sumOf { bandPower(healthy, it).toDouble() }.toFloat())
    val known = listOf(fundamental) + harmonics
    val rOther = ratio(floor, otherPower(live, known), otherPower(healthy, known))

    if (change >= 1.3f && r1 >= 2.5f && r1 >= rHarm * 2f && r1 >= rOther * 2f) return Fault.IMBALANCE
    if (h2 < nyquist && r2 >= 2.5f && r2 >= r3 * 2f && r2 >= r1 * 1.5f && r2 >= rOther * 1.5f) return Fault.MISALIGNMENT
    if (rHarm >= 2.5f && rHarm >= r1 * 1.5f) return Fault.LOOSENESS
    if (rOther >= 2.5f && rOther >= r1 * 1.5f) return Fault.LOOSENESS
    return null
}

/** 0.5..0.95 confidence for a rule-based fault guess. */
fun ruleConfidence(healthy: Analysis, live: Analysis, fault: Fault, runningHz: Float? = null): Float {
    val f = runningHz ?: live.peakHz
    val floor = max(healthy.spectrum.sum() * 0.001f, 1e-9f)
    fun r(hz: Float) = (bandPower(live, hz) + floor) / (bandPower(healthy, hz) + floor)
    val x = when (fault) {
        Fault.IMBALANCE -> r(f) / 2.5f
        Fault.MISALIGNMENT -> r(2f * f) / 2.5f
        Fault.LOOSENESS -> (r(2f * f) + r(3f * f)) / 5f
    }
    return (ln(max(x, 1f)) * 0.15f + 0.5f).coerceIn(0.5f, 0.95f)
}
