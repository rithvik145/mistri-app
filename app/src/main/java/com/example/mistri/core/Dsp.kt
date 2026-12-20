package com.example.mistri.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

/** Band edges (Hz) used to turn a spectrum into a few comparable features. */
private val BAND_EDGES_HZ = floatArrayOf(3f, 8f, 13f, 18f, 25f, 35f, 50f, 70f, 100f)

/** Angle in degrees between two gravity vectors, or null if either is too weak to trust. */
fun angleBetween(a: FloatArray, b: FloatArray): Float? {
    val na = sqrt(a.fold(0.0) { s, v -> s + v * v }).toFloat()
    val nb = sqrt(b.fold(0.0) { s, v -> s + v * v }).toFloat()
    if (na < 5f || nb < 5f) return null
    val dot = (a[0] * b[0] + a[1] * b[1] + a[2] * b[2]) / (na * nb)
    return Math.toDegrees(acos(dot.coerceIn(-1f, 1f).toDouble())).toFloat()
}

/** Iterative radix-2 FFT, in place. Size must be a power of two. */
fun fft(re: DoubleArray, im: DoubleArray) {
    val n = re.size
    var j = 0
    for (i in 1 until n) {
        var bit = n shr 1
        while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }
        j = j xor bit
        if (i < j) {
            val tr = re[i]; re[i] = re[j]; re[j] = tr
            val ti = im[i]; im[i] = im[j]; im[j] = ti
        }
    }
    var len = 2
    while (len <= n) {
        val ang = -2.0 * PI / len
        var start = 0
        while (start < n) {
            for (k in 0 until len / 2) {
                val wr = cos(ang * k); val wi = sin(ang * k)
                val a = start + k; val b = a + len / 2
                val xr = re[b] * wr - im[b] * wi
                val xi = re[b] * wi + im[b] * wr
                re[b] = re[a] - xr; im[b] = im[a] - xi
                re[a] += xr; im[a] += xi
            }
            start += len
        }
        len = len shl 1
    }
}

/** Turn one window of 3-axis accelerometer samples into an [Analysis]. */
fun analyze(x: FloatArray, y: FloatArray, z: FloatArray, sampleRate: Float): Analysis {
    val n = x.size
    val half = n / 2
    val spectrum = FloatArray(half)
    val gravity = FloatArray(3)
    var variance = 0.0
    for ((axis, data) in arrayOf(x, y, z).withIndex()) {
        val mean = data.average()
        gravity[axis] = mean.toFloat()
        val re = DoubleArray(n)
        val im = DoubleArray(n)
        for (i in 0 until n) {
            val d = data[i] - mean
            variance += d * d / n
            re[i] = (0.5 - cos(i * 2.0 * PI / (n - 1)) * 0.5) * d // Hann window
        }
        fft(re, im)
        for (i in 0 until half) spectrum[i] += ((re[i] * re[i] + im[i] * im[i]) / (n.toDouble() * n)).toFloat()
    }
    val hzPerBin = sampleRate / n
    var peak = -1
    for (i in 0 until half) {
        if (i * hzPerBin >= 3f && (peak < 0 || spectrum[i] > spectrum[peak])) peak = i
    }
    val rms = sqrt(variance).toFloat()
    val features = FloatArray(BAND_EDGES_HZ.size) { b ->
        if (b == BAND_EDGES_HZ.size - 1) {
            log10(1e-4f + rms) * 2f
        } else {
            var p = 0f
            for (i in 0 until half) {
                val hz = i * hzPerBin
                if (hz >= BAND_EDGES_HZ[b] && hz < BAND_EDGES_HZ[b + 1]) p += spectrum[i]
            }
            log10(p + 1e-5f)
        }
    }
    return Analysis(rms, maxOf(peak, 0) * hzPerBin, spectrum, hzPerBin, features, gravity)
}

internal fun absf(v: Float) = abs(v)
