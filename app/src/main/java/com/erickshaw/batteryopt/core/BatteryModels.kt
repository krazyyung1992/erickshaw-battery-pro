package com.erickshaw.batteryopt.core

enum class BatteryType(
    val shortName: String,
    val nominalVoltage: Double,
    val minSafeSoc: Int,
    val recommendedDailyMaxSoc: Int,
    val chargerEfficiency: Double,
    val baseWhPerKm: Double,
    val defaultAh: Int,
    val maxCycles: Int
) {
    LEAD_ACID(
        shortName = "Lead-Acid (4×12V)",
        nominalVoltage = 48.0,
        minSafeSoc = 30,
        recommendedDailyMaxSoc = 100,
        chargerEfficiency = 0.78,
        baseWhPerKm = 52.0,
        defaultAh = 130,
        maxCycles = 450
    ),
    LFP(
        shortName = "Lithium LiFePO4 (16S)",
        nominalVoltage = 51.2,
        minSafeSoc = 15,
        recommendedDailyMaxSoc = 85,
        chargerEfficiency = 0.90,
        baseWhPerKm = 46.0,
        defaultAh = 105,
        maxCycles = 2500
    )
}

enum class PassengerLoad(val labelEn: String, val labelHi: String, val drainFactor: Double) {
    SOLO("Driver Only", "Sirf Driver", 0.85),
    LIGHT("1–2 Passengers", "1–2 Sawari", 1.00),
    MEDIUM("3–4 Passengers", "3–4 Sawari", 1.18),
    HEAVY("Full + Luggage", "Full + Samaan", 1.38)
}

enum class RoadType(val labelEn: String, val labelHi: String, val drainFactor: Double) {
    FLAT("Flat Road", "Seedhi Sadak", 1.00),
    TRAFFIC("City Traffic", "Bheed / Stop-Go", 1.18),
    SLOPE("Flyover / Slope", "Chadhayi / Pul", 1.36)
}

enum class SpeedZone(val labelEn: String, val labelHi: String) {
    IDLE("Stopped", "Ruka Hua"),
    ECO("Eco Sweet Spot", "Best Eco Speed"),
    MODERATE("Moderate Drain", "Medium Khapat"),
    HIGH("Heavy Drain!", "Zyada Drain!")
}

data class BatteryProfile(
    val type: BatteryType = BatteryType.LEAD_ACID,
    val capacityAh: Int = 130,
    val chargerAmps: Int = 15,
    val electricityRateInr: Double = 8.0,
    val sohPercent: Int = 92,
    val ageMonths: Int = 6,
    val currentSoc: Int = 75,
    val currentVoltage: Double = 49.4,
    val passengerLoad: PassengerLoad = PassengerLoad.MEDIUM,
    val roadType: RoadType = RoadType.TRAFFIC,
    val targetSpeedKmh: Int = 20,
    val isHinglish: Boolean = true
)

data class RangeEstimate(
    val safeRemainingKm: Double,
    val maxRemainingKm: Double,
    val ecoBonusKm: Double,
    val effectiveWhPerKm: Double,
    val costPerKmInr: Double,
    val isLowBatteryAlert: Boolean,
    val warningEn: String?,
    val warningHi: String?
)

data class ChargePlan(
    val startSoc: Int,
    val targetSoc: Int,
    val ahToAdd: Double,
    val wallKwh: Double,
    val costInr: Double,
    val estimatedMinutes: Int,
    val recommendedNoteEn: String,
    val recommendedNoteHi: String
)

data class DailyLogEntry(
    val id: String,
    val dateLabel: String,
    val timestampMs: Long,
    val kmDriven: Double,
    val unitsKwh: Double,
    val chargeCostInr: Double,
    val earningsInr: Double
) {
    val netProfitInr: Double get() = earningsInr - chargeCostInr
    val costPerKmInr: Double get() = if (kmDriven > 0.0) chargeCostInr / kmDriven else 0.0
    val whPerKm: Double get() = if (kmDriven > 0.0) (unitsKwh * 1000.0) / kmDriven else 0.0
    // Approx petrol auto fuel cost ~ ₹3.80/km for comparison
    val estimatedFuelSavingsInr: Double get() = (kmDriven * 3.80 - chargeCostInr).coerceAtLeast(0.0)
}

data class MaintenanceTask(
    val id: String,
    val batteryType: BatteryType?, // null means both
    val intervalDays: Int,
    val titleEn: String,
    val titleHi: String,
    val detailEn: String,
    val detailHi: String,
    val lastDoneMs: Long = 0L
)

data class ChargeTimerState(
    val isRunning: Boolean = false,
    val startTimeMs: Long = 0L,
    val endTimeMs: Long = 0L,
    val remainingSeconds: Long = 0L,
    val targetSoc: Int = 85,
    val estimatedCostInr: Double = 0.0,
    val isComplete: Boolean = false
)
