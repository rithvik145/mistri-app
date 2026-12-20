package com.example.mistri.core

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private fun JSONArray.floats() = FloatArray(length()) { getDouble(it).toFloat() }
private fun FloatArray.toJson() = JSONArray().also { a -> forEach { a.put(it.toDouble()) } }

private fun Analysis.toJson() = JSONObject()
    .put("rms", rms.toDouble()).put("peak", peakHz.toDouble()).put("spec", spectrum.toJson())
    .put("hz", hzPerBin.toDouble()).put("feat", features.toJson()).put("grav", gravity.toJson())

private fun analysisFrom(o: JSONObject) = Analysis(
    o.getDouble("rms").toFloat(), o.getDouble("peak").toFloat(), o.getJSONArray("spec").floats(),
    o.getDouble("hz").toFloat(), o.getJSONArray("feat").floats(), o.getJSONArray("grav").floats(),
)

private fun Learned.toJson() = JSONObject()
    .put("mean", mean.toJson()).put("spread", spread.toJson()).put("rms", rms.toDouble()).put("base", baseline.toJson())

private fun learnedFrom(o: JSONObject) = Learned(
    o.getJSONArray("mean").floats(), o.getJSONArray("spread").floats(),
    o.getDouble("rms").toFloat(), analysisFrom(o.getJSONObject("base")),
)

private fun driftToJson(points: List<DayPoint>) = JSONArray().also { a ->
    points.forEach { a.put(JSONObject().put("day", it.day).put("n", it.windows).put("ratio", it.strengthRatio.toDouble()).put("score", it.score.toDouble())) }
}

private fun driftFromJson(a: JSONArray?): List<DayPoint> {
    if (a == null) return emptyList()
    return (0 until a.length()).mapNotNull {
        runCatching {
            val o = a.getJSONObject(it)
            DayPoint(o.getLong("day"), o.getInt("n"), o.getDouble("ratio").toFloat(), o.getDouble("score").toFloat())
        }.getOrNull()
    }
}

/** Machines and their learned baselines. */
class MachineStore(context: Context) {
    private val file = File(context.filesDir, "machines.json")

    fun load(): Pair<List<Machine>, String?> = runCatching {
        val root = JSONObject(file.readText())
        val arr = root.getJSONArray("machines")
        val list = (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Machine(
                o.getString("id"), o.getString("name"),
                o.optJSONObject("learned")?.let(::learnedFrom),
                driftFromJson(o.optJSONArray("drift")),
            )
        }
        list to root.optString("selected").ifBlank { null }
    }.getOrElse { emptyList<Machine>() to null }

    fun save(list: List<Machine>, selected: String?) {
        val arr = JSONArray()
        list.forEach { m ->
            val o = JSONObject().put("id", m.id).put("name", m.name).put("drift", driftToJson(m.drift))
            m.learned?.let { o.put("learned", it.toJson()) }
            arr.put(o)
        }
        val tmp = File(file.path + ".tmp")
        tmp.writeText(JSONObject().put("machines", arr).put("selected", selected ?: "").toString())
        tmp.renameTo(file)
    }
}

/** Alert history. */
class HistoryStore(context: Context) {
    private val file = File(context.filesDir, "history.json")

    fun load(): List<AlertRecord> = runCatching {
        val a = JSONArray(file.readText())
        (0 until a.length()).map {
            val o = a.getJSONObject(it)
            AlertRecord(
                o.getString("id"), o.getString("machine"), o.getLong("time"),
                o.optString("fault").takeIf { s -> s.isNotEmpty() }?.let { s -> Fault.valueOf(s) },
                o.getDouble("change").toFloat(), o.getDouble("ratio").toFloat(), o.getDouble("peak").toFloat(),
                o.optString("verdict").takeIf { s -> s.isNotEmpty() }?.let { s -> Verdict.valueOf(s) },
            )
        }
    }.getOrElse { emptyList() }

    fun save(list: List<AlertRecord>) {
        val a = JSONArray()
        list.takeLast(200).forEach {
            a.put(JSONObject().put("id", it.id).put("machine", it.machineId).put("time", it.time)
                .put("fault", it.fault?.name ?: "").put("change", it.change.toDouble())
                .put("ratio", it.strengthRatio.toDouble()).put("peak", it.peakHz.toDouble())
                .put("verdict", it.verdict?.name ?: ""))
        }
        val tmp = File(file.path + ".tmp")
        tmp.writeText(a.toString())
        tmp.renameTo(file)
    }
}
