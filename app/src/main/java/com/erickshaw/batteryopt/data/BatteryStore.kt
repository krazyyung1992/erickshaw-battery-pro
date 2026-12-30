package com.erickshaw.batteryopt.data

import android.content.Context
import android.content.SharedPreferences
import com.erickshaw.batteryopt.core.BatteryCalculator
import com.erickshaw.batteryopt.core.BatteryProfile
import com.erickshaw.batteryopt.core.BatteryType
import com.erickshaw.batteryopt.core.ChargeTimerState
import com.erickshaw.batteryopt.core.DailyLogEntry
import com.erickshaw.batteryopt.core.MaintenanceTask
import com.erickshaw.batteryopt.core.PassengerLoad
import com.erickshaw.batteryopt.core.RoadType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject

class BatteryStore(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("erickshaw_battery_prefs", Context.MODE_PRIVATE)

    private val _profile = MutableStateFlow(loadProfile())
    val profile: StateFlow<BatteryProfile> = _profile.asStateFlow()

    private val _logs = MutableStateFlow(loadLogs())
    val logs: StateFlow<List<DailyLogEntry>> = _logs.asStateFlow()

    private val _maintenance = MutableStateFlow(loadMaintenance())
    val maintenance: StateFlow<List<MaintenanceTask>> = _maintenance.asStateFlow()

    private val _timerState = MutableStateFlow(ChargeTimerState())
    val timerState: StateFlow<ChargeTimerState> = _timerState.asStateFlow()

    fun updateProfile(transform: (BatteryProfile) -> BatteryProfile) {
        val next = transform(_profile.value)
        _profile.value = next
        saveProfile(next)
    }

    fun addLog(entry: DailyLogEntry) {
        _logs.update { current ->
            (listOf(entry) + current).take(90).also(::saveLogs)
        }
    }

    fun deleteLog(id: String) {
        _logs.update { current ->
            current.filterNot { it.id == id }.also(::saveLogs)
        }
    }

    fun markMaintenanceDone(taskId: String) {
        val now = System.currentTimeMillis()
        _maintenance.update { list ->
            list.map { if (it.id == taskId) it.copy(lastDoneMs = now) else it }.also(::saveMaintenance)
        }
    }

    fun updateTimerState(state: ChargeTimerState) {
        _timerState.value = state
    }

    private fun loadProfile(): BatteryProfile {
        val typeName = prefs.getString("type", BatteryType.LEAD_ACID.name) ?: BatteryType.LEAD_ACID.name
        val type = runCatching { BatteryType.valueOf(typeName) }.getOrDefault(BatteryType.LEAD_ACID)
        val loadName = prefs.getString("load", PassengerLoad.MEDIUM.name) ?: PassengerLoad.MEDIUM.name
        val load = runCatching { PassengerLoad.valueOf(loadName) }.getOrDefault(PassengerLoad.MEDIUM)
        val roadName = prefs.getString("road", RoadType.TRAFFIC.name) ?: RoadType.TRAFFIC.name
        val road = runCatching { RoadType.valueOf(roadName) }.getOrDefault(RoadType.TRAFFIC)
        val soc = prefs.getInt("soc", 75)
        val voltage = prefs.getFloat("voltage", BatteryCalculator.socToVoltage(type, soc).toFloat()).toDouble()

        return BatteryProfile(
            type = type,
            capacityAh = prefs.getInt("ah", type.defaultAh),
            chargerAmps = prefs.getInt("charger_a", 15),
            electricityRateInr = prefs.getFloat("rate_inr", 8.0f).toDouble(),
            sohPercent = prefs.getInt("soh", 92),
            ageMonths = prefs.getInt("age_months", 6),
            currentSoc = soc,
            currentVoltage = voltage,
            passengerLoad = load,
            roadType = road,
            targetSpeedKmh = prefs.getInt("target_speed", 20),
            isHinglish = prefs.getBoolean("hinglish", true)
        )
    }

    private fun saveProfile(p: BatteryProfile) {
        prefs.edit()
            .putString("type", p.type.name)
            .putInt("ah", p.capacityAh)
            .putInt("charger_a", p.chargerAmps)
            .putFloat("rate_inr", p.electricityRateInr.toFloat())
            .putInt("soh", p.sohPercent)
            .putInt("age_months", p.ageMonths)
            .putInt("soc", p.currentSoc)
            .putFloat("voltage", p.currentVoltage.toFloat())
            .putString("load", p.passengerLoad.name)
            .putString("road", p.roadType.name)
            .putInt("target_speed", p.targetSpeedKmh)
            .putBoolean("hinglish", p.isHinglish)
            .apply()
    }

    private fun loadLogs(): List<DailyLogEntry> {
        val raw = prefs.getString("daily_logs", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        DailyLogEntry(
                            id = o.getString("id"),
                            dateLabel = o.getString("date"),
                            timestampMs = o.getLong("ts"),
                            kmDriven = o.getDouble("km"),
                            unitsKwh = o.getDouble("units"),
                            chargeCostInr = o.getDouble("cost"),
                            earningsInr = o.getDouble("earnings")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveLogs(entries: List<DailyLogEntry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("date", e.dateLabel)
                put("ts", e.timestampMs)
                put("km", e.kmDriven)
                put("units", e.unitsKwh)
                put("cost", e.chargeCostInr)
                put("earnings", e.earningsInr)
            })
        }
        prefs.edit().putString("daily_logs", arr.toString()).apply()
    }

    private fun loadMaintenance(): List<MaintenanceTask> {
        val raw = prefs.getString("maint_dates", null)
        val map = if (raw != null) {
            runCatching {
                val obj = JSONObject(raw)
                obj.keys().asSequence().associateWith { obj.optLong(it, 0L) }
            }.getOrDefault(emptyMap())
        } else {
            emptyMap()
        }
        return BatteryCalculator.defaultMaintenanceTasks().map { task ->
            task.copy(lastDoneMs = map[task.id] ?: 0L)
        }
    }

    private fun saveMaintenance(tasks: List<MaintenanceTask>) {
        val obj = JSONObject()
        tasks.forEach { obj.put(it.id, it.lastDoneMs) }
        prefs.edit().putString("maint_dates", obj.toString()).apply()
    }
}
