package com.example.mistri.core

import java.util.UUID

enum class Status { NO_BASELINE, LEARNING, NORMAL, CHECKING, ALERT, STOPPED, MOVED }
enum class Fault { IMBALANCE, LOOSENESS, MISALIGNMENT }
enum class Verdict { REAL, FALSE_ALARM }

/** One analysed window of accelerometer data. */
class Analysis(
    val rms: Float,
    val peakHz: Float,
    val spectrum: FloatArray,
    val hzPerBin: Float,
    val features: FloatArray,
    val gravity: FloatArray,
)

/** What "normal" looks like for one machine. */
class Learned(
    val mean: FloatArray,
    val spread: FloatArray,
    val rms: Float,
    val baseline: Analysis,
)

data class DayPoint(val day: Long, val windows: Int, val strengthRatio: Float, val score: Float)

data class Drift(val percentPer30Days: Float, val days: Int, val latestRatio: Float)

data class Machine(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val learned: Learned? = null,
    val drift: List<DayPoint> = emptyList(),
)

data class AlertRecord(
    val id: String = UUID.randomUUID().toString(),
    val machineId: String,
    val time: Long,
    val fault: Fault?,
    val change: Float,
    val strengthRatio: Float,
    val peakHz: Float,
    val verdict: Verdict? = null,
)

data class Tally(val alerts: Int, val real: Int, val falseAlarms: Int, val unmarked: Int)

fun List<AlertRecord>.tally(): Tally {
    val real = count { it.verdict == Verdict.REAL }
    val fa = count { it.verdict == Verdict.FALSE_ALARM }
    return Tally(size, real, fa, size - real - fa)
}
