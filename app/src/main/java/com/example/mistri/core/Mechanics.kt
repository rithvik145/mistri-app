package com.example.mistri.core

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Kind of workshop in the offline list. */
enum class Shop(val code: Char) { MOTOR('M'), ELECTRIC('E'), WELD('W'), MECHANIC('G') }

data class Mechanic(
    val lat: Double, val lon: Double, val shop: Shop, val name: String, val phone: String, val place: String,
    val km: Double = 0.0,
)

/**
 * Offline list of repair workshops (from OpenStreetMap, bundled in assets/data/mechanics.tsv),
 * ranked by distance and by how well the kind of workshop fits the issue.
 */
object Mechanics {
    private var all: List<Mechanic>? = null

    /** Which workshops suit each issue, best first. null = no specific issue. */
    fun preference(fault: Fault?): List<Shop> = when (fault) {
        Fault.IMBALANCE -> listOf(Shop.MOTOR, Shop.MECHANIC, Shop.ELECTRIC, Shop.WELD)
        Fault.MISALIGNMENT -> listOf(Shop.MOTOR, Shop.WELD, Shop.MECHANIC, Shop.ELECTRIC)
        Fault.LOOSENESS -> listOf(Shop.WELD, Shop.MECHANIC, Shop.MOTOR, Shop.ELECTRIC)
        null -> listOf(Shop.MOTOR, Shop.ELECTRIC, Shop.MECHANIC, Shop.WELD)
    }

    /** Text for a Google Maps search that fits the issue. */
    fun mapQuery(fault: Fault?): String = when (fault) {
        Fault.IMBALANCE -> "motor rewinding and balancing repair near me"
        Fault.MISALIGNMENT -> "motor shaft alignment and coupling repair near me"
        Fault.LOOSENESS -> "machine fitter welding and fabrication near me"
        null -> "electric motor and pump repair near me"
    }

    private suspend fun load(context: Context): List<Mechanic> = all ?: withContext(Dispatchers.IO) {
        val list = ArrayList<Mechanic>(60_000)
        runCatching {
            context.assets.open("data/mechanics.tsv").bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    val f = line.split('\t')
                    if (f.size < 6) return@forEach
                    val lat = f[0].toDoubleOrNull() ?: return@forEach
                    val lon = f[1].toDoubleOrNull() ?: return@forEach
                    val shop = Shop.entries.firstOrNull { it.code == f[2].firstOrNull() } ?: Shop.MECHANIC
                    list += Mechanic(lat, lon, shop, f[3], f[4], f[5])
                }
            }
        }
        list.also { all = it }
    }

    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1); val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }

    /** Up to [limit] workshops near (lat, lon), best fit for [fault] first. */
    suspend fun near(context: Context, lat: Double, lon: Double, fault: Fault?, limit: Int = 30): List<Mechanic> {
        val list = load(context)
        return withContext(Dispatchers.Default) {
            val pref = preference(fault)
            val weight = mapOf(pref[0] to 1.0, pref[1] to 1.5, pref[2] to 2.0, pref[3] to 2.6)
            // quick box filter (~150 km) before the exact distance
            val box = 1.4
            list.asSequence()
                .filter { kotlin.math.abs(it.lat - lat) < box && kotlin.math.abs(it.lon - lon) < box * 1.2 }
                .map { it.copy(km = distanceKm(lat, lon, it.lat, it.lon)) }
                .filter { it.km <= 150.0 }
                .sortedBy { it.km * (weight[it.shop] ?: 3.0) + if (it.phone.isNotBlank()) 0.0 else 0.3 }
                .take(limit)
                .toList()
        }
    }

    fun hasLocationPermission(context: Context) =
        ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_COARSE_LOCATION) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED

    /** Phone's location from its own sensors and cell/Wi-Fi fix; nothing leaves the phone. */
    @SuppressLint("MissingPermission")
    suspend fun locate(context: Context): Location? {
        if (!hasLocationPermission(context)) return null
        val lm = context.getSystemService(LocationManager::class.java) ?: return null
        val providers = lm.getProviders(true)
        val last = providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
        if (last != null && System.currentTimeMillis() - last.time < 6 * 60 * 60 * 1000L) return last
        if (Build.VERSION.SDK_INT >= 30) {
            val provider = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.FUSED_PROVIDER, LocationManager.GPS_PROVIDER)
                .firstOrNull { it in providers }
            if (provider != null) {
                val fresh = withTimeoutOrNull(15_000) {
                    suspendCancellableCoroutine<Location?> { cont ->
                        val cancel = CancellationSignal()
                        cont.invokeOnCancellation { cancel.cancel() }
                        lm.getCurrentLocation(provider, cancel, context.mainExecutor) { cont.resume(it) }
                    }
                }
                if (fresh != null) return fresh
            }
        }
        return last
    }
}
