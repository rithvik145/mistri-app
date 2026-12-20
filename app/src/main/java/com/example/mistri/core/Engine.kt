package com.example.mistri.core

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.CountDownTimer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.concurrent.TimeUnit

enum class Event { LEARNED, LEARN_FAILED, ALERT, RECOVERED, MOVED }

private const val WINDOW = 512
private const val HOP = 256
private const val LEARN_SECONDS = 30

/** Holds everything the screens show, and runs the vibration watching. */
object Engine : SensorEventListener {
    private lateinit var app: Context
    private lateinit var machineStore: MachineStore
    private lateinit var historyStore: HistoryStore
    private var sensors: SensorManager? = null
    private var accelerometer: Sensor? = null
    private val detector = Detector()
    private var timer: CountDownTimer? = null

    // sample window
    private val xs = FloatArray(WINDOW)
    private val ys = FloatArray(WINDOW)
    private val zs = FloatArray(WINDOW)
    private val ts = LongArray(WINDOW)
    private var filled = 0

    // drift
    private var driftDays: List<DayPoint> = emptyList()
    private var driftUnsaved = 0

    var onEvent: ((Event, Fault?) -> Unit)? = null

    var status by mutableStateOf(Status.NO_BASELINE); private set
    var score by mutableFloatStateOf(0f); private set
    var live by mutableStateOf<Analysis?>(null); private set
    var baseline by mutableStateOf<Analysis?>(null); private set
    var sampleRate by mutableFloatStateOf(0f); private set
    var secondsLeft by mutableIntStateOf(0); private set
    var fault by mutableStateOf<Fault?>(null); private set
    var drift by mutableStateOf<Drift?>(null); private set
    var listening by mutableStateOf(false); private set
    var machines by mutableStateOf<List<Machine>>(emptyList()); private set
    var selectedId by mutableStateOf(""); private set
    var history by mutableStateOf<List<AlertRecord>>(emptyList()); private set

    val hasAccelerometer get() = accelerometer != null
    val selected: Machine get() = machines.firstOrNull { it.id == selectedId } ?: machines.first()
    val ratio: Float get() = live?.let { it.rms / (baseline?.rms ?: it.rms).coerceAtLeast(1e-6f) } ?: 0f

    fun init(context: Context, defaultMachineName: String) {
        if (::app.isInitialized) return
        app = context.applicationContext
        machineStore = MachineStore(app)
        historyStore = HistoryStore(app)
        sensors = app.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val (list, sel) = machineStore.load()
        machines = list.ifEmpty { listOf(Machine(name = defaultMachineName)) }
        selectedId = sel?.takeIf { id -> machines.any { it.id == id } } ?: machines.first().id
        history = historyStore.load()
        applyMachine()
    }

    // ---- machines -------------------------------------------------------------------------

    private fun persistMachines() = machineStore.save(machines, selectedId)

    private fun applyMachine() {
        timer?.cancel(); timer = null
        secondsLeft = 0; fault = null; filled = 0
        val m = selected
        driftDays = m.drift; driftUnsaved = 0
        drift = driftOf(driftDays)
        if (m.learned != null) detector.restore(m.learned) else detector.forget()
        status = detector.status; baseline = detector.baseline; score = 0f; live = null
    }

    fun selectMachine(id: String) {
        if (id == selectedId) return
        flushDrift(); selectedId = id; persistMachines(); applyMachine()
    }

    fun addMachine(name: String) {
        flushDrift()
        val m = Machine(name = name.trim().ifBlank { "Machine ${machines.size + 1}" })
        machines = machines + m; selectedId = m.id; persistMachines(); applyMachine()
    }

    fun renameMachine(id: String, name: String) {
        machines = machines.map { if (it.id == id) it.copy(name = name.trim().ifBlank { it.name }) else it }
        persistMachines()
    }

    fun deleteMachine(id: String) {
        if (machines.size <= 1) return
        val wasSelected = id == selectedId
        machines = machines.filter { it.id != id }
        history = history.filter { it.machineId != id }; historyStore.save(history)
        if (wasSelected) selectedId = machines.first().id
        persistMachines()
        if (wasSelected) applyMachine()
    }

    fun machineName(id: String) = machines.firstOrNull { it.id == id }?.name ?: ""

    // ---- history --------------------------------------------------------------------------

    fun mark(id: String, verdict: Verdict?) {
        history = history.map { if (it.id == id) it.copy(verdict = verdict) else it }
        historyStore.save(history)
    }

    // ---- watching -------------------------------------------------------------------------

    fun startListening() {
        if (listening) return
        val s = accelerometer ?: return
        filled = 0
        sensors?.registerListener(this, s, SensorManager.SENSOR_DELAY_FASTEST)
        listening = true
    }

    fun stopListening() {
        flushDrift()
        if (!listening) return
        sensors?.unregisterListener(this)
        listening = false; filled = 0
        if (status == Status.CHECKING || status == Status.ALERT || status == Status.STOPPED) {
            // keep the baseline but drop the stale alarm state
            selected.learned?.let { detector.restore(it) }
            status = detector.status; score = 0f; fault = null
        }
    }

    fun startLearning() {
        timer?.cancel()
        detector.startLearning()
        status = detector.status; baseline = null; fault = null; score = 0f
        filled = 0
        if (!listening) startListening()
        secondsLeft = LEARN_SECONDS
        timer = object : CountDownTimer(LEARN_SECONDS * 1000L, 1000L) {
            override fun onTick(ms: Long) { secondsLeft = ((ms + 999) / 1000).toInt() }
            override fun onFinish() { secondsLeft = 0; finishLearning() }
        }.start()
    }

    private fun finishLearning() {
        val ok = detector.finishLearning()
        status = detector.status; baseline = detector.baseline
        if (ok) {
            driftDays = emptyList(); driftUnsaved = 0; drift = null
            machines = machines.map { if (it.id == selectedId) it.copy(learned = detector.learned(), drift = emptyList()) else it }
            persistMachines()
        }
        onEvent?.invoke(if (ok) Event.LEARNED else Event.LEARN_FAILED, null)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onSensorChanged(e: SensorEvent) {
        xs[filled] = e.values[0]; ys[filled] = e.values[1]; zs[filled] = e.values[2]; ts[filled] = e.timestamp
        filled++
        if (filled < WINDOW) return
        val seconds = (ts[WINDOW - 1] - ts[0]) / 1e9f
        if (seconds > 0f) {
            sampleRate = (WINDOW - 1) / seconds
            onWindow(analyze(xs, ys, zs, sampleRate))
        }
        xs.copyInto(xs, 0, HOP, WINDOW); ys.copyInto(ys, 0, HOP, WINDOW)
        zs.copyInto(zs, 0, HOP, WINDOW); ts.copyInto(ts, 0, HOP, WINDOW)
        filled = HOP
    }

    private fun onWindow(a: Analysis) {
        val before = status
        live = a
        status = detector.add(a)
        score = detector.score
        val base = detector.baseline
        val change = a.rms / (base?.rms ?: a.rms).coerceAtLeast(1e-6f)

        if (status == Status.NORMAL || status == Status.CHECKING || status == Status.ALERT) trackDrift(change, score)

        if (status == Status.ALERT && before != Status.ALERT && base != null) {
            fault = classify(base, a, change)
            val record = AlertRecord(
                machineId = selectedId, time = System.currentTimeMillis(), fault = fault,
                change = score, strengthRatio = change, peakHz = a.peakHz,
            )
            history = (history + record).takeLast(200); historyStore.save(history)
            onEvent?.invoke(Event.ALERT, fault)
        }
        if (status == Status.NORMAL && before == Status.ALERT) { fault = null; onEvent?.invoke(Event.RECOVERED, null) }
        if (status == Status.MOVED && before != Status.MOVED) onEvent?.invoke(Event.MOVED, null)
        if (status == Status.NORMAL || status == Status.MOVED) fault = null
        Owner.onStatus(status, fault)
    }

    private fun trackDrift(ratio: Float, score: Float) {
        val day = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())
        driftDays = addToDay(driftDays, day, ratio, score)
        if (++driftUnsaved >= 120) flushDrift()
    }

    private fun flushDrift() {
        if (driftUnsaved == 0) return
        driftUnsaved = 0
        drift = driftOf(driftDays)
        machines = machines.map { if (it.id == selectedId) it.copy(drift = driftDays) else it }
        persistMachines()
    }
}
