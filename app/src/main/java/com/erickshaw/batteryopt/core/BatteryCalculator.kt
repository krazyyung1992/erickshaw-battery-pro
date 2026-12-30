package com.erickshaw.batteryopt.core

import java.util.Locale
import kotlin.math.roundToInt

/**
 * Physics & chemistry estimator tuned for Indian 48V Lead-Acid (4x12V)
 * and 51.2V LiFePO4 (16S) e-rickshaw battery packs.
 */
object BatteryCalculator {

    private val LEAD_ACID_CURVE = listOf(
        45.6 to 0,
        46.6 to 10,
        47.2 to 20,
        47.7 to 30,
        48.2 to 40,
        48.6 to 50,
        48.9 to 60,
        49.3 to 70,
        49.6 to 80,
        50.1 to 90,
        50.8 to 100
    )

    private val LFP_CURVE = listOf(
        48.0 to 0,
        50.0 to 10,
        50.8 to 20,
        51.6 to 30,
        52.0 to 40,
        52.2 to 50,
        52.4 to 60,
        52.6 to 70,
        52.9 to 80,
        53.6 to 90,
        54.8 to 100
    )

    fun voltageToSoc(type: BatteryType, restingVoltage: Double): Int {
        val curve = if (type == BatteryType.LEAD_ACID) LEAD_ACID_CURVE else LFP_CURVE
        if (restingVoltage <= curve.first().first) return 0
        if (restingVoltage >= curve.last().first) return 100

        for (i in 0 until curve.size - 1) {
            val (v1, s1) = curve[i]
            val (v2, s2) = curve[i + 1]
            if (restingVoltage in v1..v2) {
                val ratio = (restingVoltage - v1) / (v2 - v1)
                return (s1 + ratio * (s2 - s1)).roundToInt().coerceIn(0, 100)
            }
        }
        return 50
    }

    fun socToVoltage(type: BatteryType, soc: Int): Double {
        val clamped = soc.coerceIn(0, 100)
        val curve = if (type == BatteryType.LEAD_ACID) LEAD_ACID_CURVE else LFP_CURVE
        for (i in 0 until curve.size - 1) {
            val (v1, s1) = curve[i]
            val (v2, s2) = curve[i + 1]
            if (clamped in s1..s2) {
                val ratio = (clamped - s1).toDouble() / (s2 - s1).toDouble()
                val v = v1 + ratio * (v2 - v1)
                return (v * 10.0).roundToInt() / 10.0
            }
        }
        return curve.last().first
    }

    fun speedDrainFactor(speedKmh: Int): Double = when {
        speedKmh <= 16 -> 0.94
        speedKmh <= 21 -> 1.00 // Sweet spot for e-rickshaw motor/controller efficiency
        speedKmh <= 24 -> 1.12
        speedKmh <= 27 -> 1.26
        else -> 1.40
    }

    fun classifySpeed(speedKmh: Float): SpeedZone = when {
        speedKmh < 3f -> SpeedZone.IDLE
        speedKmh <= 22f -> SpeedZone.ECO
        speedKmh <= 26f -> SpeedZone.MODERATE
        else -> SpeedZone.HIGH
    }

    fun estimateRange(profile: BatteryProfile): RangeEstimate {
        val type = profile.type
        val totalPackWh = type.nominalVoltage * profile.capacityAh * (profile.sohPercent.coerceIn(30, 100) / 100.0)
        val effectiveWhPerKm = type.baseWhPerKm *
            profile.passengerLoad.drainFactor *
            profile.roadType.drainFactor *
            speedDrainFactor(profile.targetSpeedKmh)

        val ecoWhPerKm = type.baseWhPerKm *
            profile.passengerLoad.drainFactor *
            profile.roadType.drainFactor *
            speedDrainFactor(20)

        val maxUsableFraction = (profile.currentSoc.coerceIn(0, 100)) / 100.0
        val safeFraction = ((profile.currentSoc - type.minSafeSoc).coerceAtLeast(0)) / 100.0

        // Lead-Acid Peukert sag reduces effective capacity slightly at higher load/speed
        val peukertFactor = if (type == BatteryType.LEAD_ACID && profile.targetSpeedKmh > 22) 0.92 else 1.0

        val maxRemainingKm = (totalPackWh * maxUsableFraction * peukertFactor) / effectiveWhPerKm
        val safeRemainingKm = (totalPackWh * safeFraction * peukertFactor) / effectiveWhPerKm
        val ecoSafeKm = (totalPackWh * safeFraction) / ecoWhPerKm
        val ecoBonusKm = (ecoSafeKm - safeRemainingKm).coerceAtLeast(0.0)

        val wallWhPerKm = effectiveWhPerKm / type.chargerEfficiency
        val costPerKmInr = (wallWhPerKm / 1000.0) * profile.electricityRateInr

        val isLow = profile.currentSoc <= type.minSafeSoc
        val warningEn = when {
            isLow && type == BatteryType.LEAD_ACID ->
                "Low battery (${profile.currentSoc}%)! Plug in soon to avoid sulfation & deep discharge damage."
            isLow && type == BatteryType.LFP ->
                "Low battery (${profile.currentSoc}%)! Charge soon to protect cell balance."
            profile.targetSpeedKmh > 24 ->
                "Slow down to 18–22 km/h to gain ~${String.format(Locale.US, "%.1f", ecoBonusKm)} extra km!"
            else -> null
        }
        val warningHi = when {
            isLow && type == BatteryType.LEAD_ACID ->
                "Battery low hai (${profile.currentSoc}%)! Deep discharge se bachne ke liye jaldi charge lagayein."
            isLow && type == BatteryType.LFP ->
                "Battery low hai (${profile.currentSoc}%)! Cell safety ke liye jaldi charge lagayein."
            profile.targetSpeedKmh > 24 ->
                "Speed 18–22 km/h rakhne par lagbhag ${String.format(Locale.US, "%.1f", ecoBonusKm)} km extra chalega!"
            else -> null
        }

        return RangeEstimate(
            safeRemainingKm = safeRemainingKm,
            maxRemainingKm = maxRemainingKm,
            ecoBonusKm = ecoBonusKm,
            effectiveWhPerKm = effectiveWhPerKm,
            costPerKmInr = costPerKmInr,
            isLowBatteryAlert = isLow,
            warningEn = warningEn,
            warningHi = warningHi
        )
    }

    fun calculateChargePlan(profile: BatteryProfile, targetSoc: Int): ChargePlan {
        val type = profile.type
        val start = profile.currentSoc.coerceIn(0, 100)
        val target = targetSoc.coerceIn(start, 100)
        val deltaSoc = (target - start).coerceAtLeast(0)

        val effectiveAh = profile.capacityAh * (profile.sohPercent.coerceIn(30, 100) / 100.0)
        val ahToAdd = effectiveAh * (deltaSoc / 100.0)
        val packKwhToAdd = (ahToAdd * type.nominalVoltage) / 1000.0
        val wallKwh = packKwhToAdd / type.chargerEfficiency
        val costInr = wallKwh * profile.electricityRateInr

        // Add taper factor above 80% for realistic Lead-Acid / LiFePO4 absorption phase
        val rawHours = ahToAdd / profile.chargerAmps.coerceAtLeast(5).toDouble()
        val taperMinutes = when {
            target <= 80 -> 0.0
            type == BatteryType.LEAD_ACID -> (target - maxOf(start, 80)) * 2.1
            else -> (target - maxOf(start, 80)) * 1.1
        }
        val totalMinutes = ((rawHours * 60.0) + taperMinutes).roundToInt().coerceAtLeast(0)

        val noteEn = if (type == BatteryType.LEAD_ACID) {
            "Let battery cool 25 min after driving. Unplug as soon as green light turns on."
        } else {
            "80–85% daily charge maximizes LiFePO4 life. Charge to 100% once a month to balance cells."
        }
        val noteHi = if (type == BatteryType.LEAD_ACID) {
            "Chalane ke 25 min baad charging lagayein. Full hote hi switch band karein (overcharge se bachein)."
        } else {
            "Rozana 80–85% charge karne se Lithium battery life double hoti hai. Mahine mein 1 baar 100% karein."
        }

        return ChargePlan(
            startSoc = start,
            targetSoc = target,
            ahToAdd = ahToAdd,
            wallKwh = wallKwh,
            costInr = costInr,
            estimatedMinutes = totalMinutes,
            recommendedNoteEn = noteEn,
            recommendedNoteHi = noteHi
        )
    }

    fun formatDuration(minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }

    fun formatCountdown(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val h = safe / 3600
        val m = (safe % 3600) / 60
        val s = safe % 60
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }

    fun defaultMaintenanceTasks(): List<MaintenanceTask> = listOf(
        MaintenanceTask(
            id = "la_water",
            batteryType = BatteryType.LEAD_ACID,
            intervalDays = 15,
            titleEn = "Distilled Water Level Check",
            titleHi = "Distilled Water Check Karein",
            detailEn = "Top up only with distilled water (never tap water/acid). Keep plates covered.",
            detailHi = "Sirf distilled water daalein (sada paani ya acid nahi). Plates doobi rehni chahiye."
        ),
        MaintenanceTask(
            id = "la_gravity",
            batteryType = BatteryType.LEAD_ACID,
            intervalDays = 30,
            titleEn = "Specific Gravity & Equalize Check",
            titleHi = "Gravity Aur Equalize Charge Check",
            detailEn = "Healthy cell gravity is ~1.260–1.280 at full charge. Check weak cells early.",
            detailHi = "Full charge par gravity 1.260–1.280 honi chahiye. Weak cell jaldi pakad mein aati hai."
        ),
        MaintenanceTask(
            id = "lfp_balance",
            batteryType = BatteryType.LFP,
            intervalDays = 30,
            titleEn = "Monthly 100% Cell Balance Charge",
            titleHi = "Mahine Mein 1 Baar 100% Balance Charge",
            detailEn = "Charge fully to 100% once a month so BMS balances all 16 cells evenly.",
            detailHi = "Mahine mein 1 baar 100% charge karein taaki BMS sabhi 16 cells balance kar sake."
        ),
        MaintenanceTask(
            id = "common_terminals",
            batteryType = null,
            intervalDays = 30,
            titleEn = "Clean Terminals & Tight Nuts",
            titleHi = "Terminals Saaf Aur Tight Karein",
            detailEn = "Loose or rusty lugs cause heating, voltage drop, and wasted range.",
            detailHi = "Loose ya zang lage terminal se garmi badhti hai aur battery range ghatti hai."
        ),
        MaintenanceTask(
            id = "common_tyre",
            batteryType = null,
            intervalDays = 7,
            titleEn = "Check Tyre Air Pressure",
            titleHi = "Tyre Hawa Pressure Check",
            detailEn = "Low tyre pressure increases battery drain by 10–15% every single day.",
            detailHi = "Kam hawa hone se har roz 10–15% zyada battery kharch hoti hai."
        )
    )
}
