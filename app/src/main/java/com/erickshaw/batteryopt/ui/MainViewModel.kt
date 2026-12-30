package com.erickshaw.batteryopt.ui

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import androidx.lifecycle.AndroidViewModel
import com.erickshaw.batteryopt.ERickshawApp
import com.erickshaw.batteryopt.core.BatteryCalculator
import com.erickshaw.batteryopt.core.BatteryProfile
import com.erickshaw.batteryopt.core.BatteryType
import com.erickshaw.batteryopt.core.ChargeTimerState
import com.erickshaw.batteryopt.core.DailyLogEntry
import com.erickshaw.batteryopt.core.MaintenanceTask
import com.erickshaw.batteryopt.core.PassengerLoad
import com.erickshaw.batteryopt.core.RoadType
import com.erickshaw.batteryopt.service.ChargeTimerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val store = (application as ERickshawApp).store

    val profile: StateFlow<BatteryProfile> = store.profile
    val logs: StateFlow<List<DailyLogEntry>> = store.logs
    val maintenance: StateFlow<List<MaintenanceTask>> = store.maintenance
    val timerState: StateFlow<ChargeTimerState> = store.timerState

    private val _liveSpeedKmh = MutableStateFlow(0f)
    val liveSpeedKmh: StateFlow<Float> = _liveSpeedKmh.asStateFlow()

    private val _isGpsActive = MutableStateFlow(false)
    val isGpsActive: StateFlow<Boolean> = _isGpsActive.asStateFlow()

    private var locationManager: LocationManager? = null
    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            if (location.hasSpeed()) {
                val kmh = (location.speed * 3.6f).coerceIn(0f, 60f)
                _liveSpeedKmh.value = kmh
            }
        }
    }

    fun toggleLanguage() {
        store.updateProfile { it.copy(isHinglish = !it.isHinglish) }
    }

    fun setBatteryType(type: BatteryType) {
        store.updateProfile { current ->
            val voltage = BatteryCalculator.socToVoltage(type, current.currentSoc)
            current.copy(
                type = type,
                capacityAh = type.defaultAh,
                currentVoltage = voltage
            )
        }
    }

    fun setSoc(soc: Int) {
        val clamped = soc.coerceIn(0, 100)
        store.updateProfile { current ->
            current.copy(
                currentSoc = clamped,
                currentVoltage = BatteryCalculator.socToVoltage(current.type, clamped)
            )
        }
    }

    fun setVoltage(voltage: Double) {
        val clamped = voltage.coerceIn(44.0, 56.0)
        store.updateProfile { current ->
            val soc = BatteryCalculator.voltageToSoc(current.type, clamped)
            current.copy(currentVoltage = clamped, currentSoc = soc)
        }
    }

    fun setCapacityAh(ah: Int) {
        store.updateProfile { it.copy(capacityAh = ah.coerceIn(40, 250)) }
    }

    fun setChargerAmps(amps: Int) {
        store.updateProfile { it.copy(chargerAmps = amps.coerceIn(5, 40)) }
    }

    fun setElectricityRate(rate: Double) {
        store.updateProfile { it.copy(electricityRateInr = rate.coerceIn(1.0, 25.0)) }
    }

    fun setSohPercent(soh: Int) {
        store.updateProfile { it.copy(sohPercent = soh.coerceIn(40, 100)) }
    }

    fun setAgeMonths(months: Int) {
        store.updateProfile { it.copy(ageMonths = months.coerceIn(0, 72)) }
    }

    fun setPassengerLoad(load: PassengerLoad) {
        store.updateProfile { it.copy(passengerLoad = load) }
    }

    fun setRoadType(road: RoadType) {
        store.updateProfile { it.copy(roadType = road) }
    }

    fun setTargetSpeed(speed: Int) {
        store.updateProfile { it.copy(targetSpeedKmh = speed.coerceIn(12, 32)) }
    }

    fun startChargeTimer(targetSoc: Int) {
        val plan = BatteryCalculator.calculateChargePlan(profile.value, targetSoc)
        val mins = plan.estimatedMinutes.coerceAtLeast(1)
        ChargeTimerService.start(getApplication(), mins, targetSoc, plan.costInr)
    }

    fun stopChargeTimer() {
        ChargeTimerService.stop(getApplication())
    }

    fun addDailyLog(km: Double, units: Double, earnings: Double) {
        val rate = profile.value.electricityRateInr
        val cost = units * rate
        val dateLabel = SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date())
        store.addLog(
            DailyLogEntry(
                id = UUID.randomUUID().toString().take(8),
                dateLabel = dateLabel,
                timestampMs = System.currentTimeMillis(),
                kmDriven = km.coerceAtLeast(0.0),
                unitsKwh = units.coerceAtLeast(0.0),
                chargeCostInr = cost.coerceAtLeast(0.0),
                earningsInr = earnings.coerceAtLeast(0.0)
            )
        )
    }

    fun deleteLog(id: String) {
        store.deleteLog(id)
    }

    fun markMaintenanceDone(taskId: String) {
        store.markMaintenanceDone(taskId)
    }

    @SuppressLint("MissingPermission")
    fun startGpsSpeedometer() {
        if (_isGpsActive.value) return
        val lm = getApplication<Application>().getSystemService(Context.LOCATION_SERVICE) as LocationManager
        locationManager = lm
        runCatching {
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 1f, locationListener)
            _isGpsActive.value = true
        }
    }

    fun stopGpsSpeedometer() {
        runCatching { locationManager?.removeUpdates(locationListener) }
        _isGpsActive.value = false
        _liveSpeedKmh.value = 0f
    }

    override fun onCleared() {
        stopGpsSpeedometer()
        super.onCleared()
    }
}
