package com.example.mistri.core

private const val KEEP_DAYS = 60
const val DRIFT_MIN_DAYS = 5

/** Fold one analysed window into today's running average. */
fun addToDay(points: List<DayPoint>, day: Long, ratio: Float, score: Float): List<DayPoint> {
    val last = points.lastOrNull()
    val merged = if (last != null && last.day == day) {
        val n = last.windows + 1
        points.dropLast(1) + DayPoint(
            day, n,
            last.strengthRatio + (ratio - last.strengthRatio) / n,
            last.score + (score - last.score) / n,
        )
    } else points + DayPoint(day, 1, ratio, score)
    return merged.filter { it.day > day - KEEP_DAYS }
}

/** Straight-line trend of daily vibration strength, as % change per 30 days. */
fun driftOf(points: List<DayPoint>): Drift? {
    val p = points.filter { it.windows >= 20 }
    if (p.size < 2) return null
    val n = p.size.toDouble()
    val mx = p.sumOf { it.day.toDouble() } / n
    val my = p.sumOf { it.strengthRatio.toDouble() } / n
    val sxx = p.sumOf { (it.day - mx) * (it.day - mx) }
    if (sxx == 0.0) return null
    val sxy = p.sumOf { (it.day - mx) * (it.strengthRatio - my) }
    val pct = ((sxy / sxx) * 30.0 / my.coerceAtLeast(1e-6) * 100.0).toFloat()
    return Drift(pct, p.size, p.last().strengthRatio)
}
