package com.example.mistri.core

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Learns what a machine's vibration normally looks like, then scores each new window
 * against it. Several bad windows in a row raise an alert; several good ones clear it.
 */
class Detector(
    private val threshold: Float = 4f,
    private val windowsToFlip: Int = 3,
    private val minWindows: Int = 6,
    private val movedDegrees: Float = 25f,
) {
    var status = Status.NO_BASELINE; private set
    var score = 0f; private set
    var baseline: Analysis? = null; private set

    private val samples = ArrayList<Analysis>()
    private var mean = FloatArray(0)
    private var spread = FloatArray(0)
    private var baselineRms = 0f
    private var bad = 0
    private var good = 0
    private var moved = 0

    fun startLearning() {
        samples.clear(); baseline = null; score = 0f; status = Status.LEARNING
    }

    fun forget() {
        samples.clear(); baseline = null; score = 0f; status = Status.NO_BASELINE
    }

    fun finishLearning(): Boolean {
        if (samples.size < minWindows) { status = Status.NO_BASELINE; return false }
        val nf = samples[0].features.size
        mean = FloatArray(nf) { i -> samples.map { it.features[i] }.average().toFloat() }
        spread = FloatArray(nf) { i ->
            val v = samples.map { val d = it.features[i] - mean[i]; d * d }.average()
            max(sqrt(v).toFloat(), 0.15f)
        }
        baselineRms = samples.map { it.rms }.average().toFloat()
        val bins = samples[0].spectrum.size
        val avgSpec = FloatArray(bins) { i -> samples.map { it.spectrum[i] }.average().toFloat() }
        val avgPeak = samples.map { it.peakHz }.average().toFloat()
        val grav = FloatArray(3) { i -> samples.map { it.gravity[i] }.average().toFloat() }
        baseline = Analysis(baselineRms, avgPeak, avgSpec, samples[0].hzPerBin, mean.copyOf(), grav)
        bad = 0; good = 0; moved = 0
        status = Status.NORMAL
        return true
    }

    fun learned(): Learned? = baseline?.let { Learned(mean, spread, baselineRms, it) }

    fun restore(l: Learned) {
        samples.clear()
        mean = l.mean.copyOf(); spread = l.spread.copyOf()
        baselineRms = l.rms; baseline = l.baseline
        bad = 0; good = 0; moved = 0; score = 0f
        status = Status.NORMAL
    }

    fun add(a: Analysis): Status {
        when (status) {
            Status.NO_BASELINE, Status.MOVED -> return status
            Status.LEARNING -> { samples.add(a); return status }
            else -> Unit
        }
        val tilt = baseline?.let { angleBetween(it.gravity, a.gravity) }
        if (tilt != null && tilt > movedDegrees) {
            moved++
            if (moved >= windowsToFlip) { score = 0f; status = Status.MOVED }
            return status
        }
        moved = 0
        if (a.rms < baselineRms * 0.25f) {
            bad = 0; good = 0; score = 0f
            status = Status.STOPPED
            return status
        }
        var worst = 0f
        for (i in a.features.indices) worst = max(worst, abs(a.features[i] - mean[i]) / spread[i])
        score = worst
        if (worst > threshold) {
            bad++; good = 0
            status = if (status == Status.ALERT || bad >= windowsToFlip) Status.ALERT else Status.CHECKING
        } else {
            good++; bad = 0
            status = if (status != Status.ALERT || good >= windowsToFlip) Status.NORMAL else Status.ALERT
        }
        return status
    }
}
