package com.example.mistri.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Random
import kotlin.math.PI
import kotlin.math.sin

/** Simulated motor: which fault is reported when extra vibration appears at 1x, 2x or 3x running speed. */
class FaultsTest {
    private fun window(runHz: Double, a1: Double, a2: Double, a3: Double, seed: Long): Analysis {
        val rnd = Random(seed)
        val v = FloatArray(512) { i ->
            val w = 2 * PI * runHz * i / 400.0
            (a1 * sin(w) + a2 * sin(2 * w + 0.6) + a3 * sin(3 * w + 1.1)).toFloat()
        }
        fun axis(k: Float, g: Float) = FloatArray(512) { v[it] * k + g + (rnd.nextGaussian() * 0.02).toFloat() }
        return analyze(axis(0.6f, 0f), axis(0.5f, 0f), axis(0.4f, 9.81f), 400f)
    }

    private fun check(expected: Fault?, a1: Double, a2: Double, a3: Double) {
        for (hz in listOf(16.0, 24.0, 25.0, 48.0)) for (seed in 1L..5L) {
            val healthy = window(hz, 0.30, 0.05, 0.03, seed)
            val live = window(hz, a1, a2, a3, seed + 100)
            assertEquals("running at $hz Hz, seed $seed", expected, classify(healthy, live, live.rms / healthy.rms))
        }
    }

    @Test fun strongRunningSpeedIsImbalance() = check(Fault.IMBALANCE, 0.95, 0.05, 0.03)
    @Test fun strongTwiceSpeedIsMisalignment() = check(Fault.MISALIGNMENT, 0.30, 0.40, 0.03)
    @Test fun mildThreeTimesSpeedIsLooseness() = check(Fault.LOOSENESS, 0.30, 0.05, 0.20)
    @Test fun strongThreeTimesSpeedIsLooseness() = check(Fault.LOOSENESS, 0.30, 0.05, 0.60)
    @Test fun unchangedVibrationHasNoFault() = check(null, 0.30, 0.05, 0.03)
}
