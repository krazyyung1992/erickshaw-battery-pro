package com.erickshaw.batteryopt

import com.erickshaw.batteryopt.core.BatteryCalculator
import com.erickshaw.batteryopt.core.BatteryProfile
import com.erickshaw.batteryopt.core.BatteryType
import com.erickshaw.batteryopt.core.PassengerLoad
import com.erickshaw.batteryopt.core.RoadType
import com.erickshaw.batteryopt.core.SpeedZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BatteryCalculatorTest {

    @Test
    fun voltageToSoc_mapsLeadAcidAndLfpAccurately() {
        assertEquals(0, BatteryCalculator.voltageToSoc(BatteryType.LEAD_ACID, 45.0))
        assertEquals(100, BatteryCalculator.voltageToSoc(BatteryType.LEAD_ACID, 51.5))
        assertEquals(50, BatteryCalculator.voltageToSoc(BatteryType.LEAD_ACID, 48.6))

        assertEquals(0, BatteryCalculator.voltageToSoc(BatteryType.LFP, 47.0))
        assertEquals(100, BatteryCalculator.voltageToSoc(BatteryType.LFP, 55.0))
        assertEquals(50, BatteryCalculator.voltageToSoc(BatteryType.LFP, 52.2))
    }

    @Test
    fun estimateRange_penalizesHighSpeedAndHeavyLoad() {
        val eco = BatteryProfile(
            type = BatteryType.LEAD_ACID,
            capacityAh = 130,
            currentSoc = 85,
            passengerLoad = PassengerLoad.LIGHT,
            roadType = RoadType.FLAT,
            targetSpeedKmh = 20
        )
        val fastHeavy = eco.copy(
            passengerLoad = PassengerLoad.HEAVY,
            roadType = RoadType.SLOPE,
            targetSpeedKmh = 29
        )

        val ecoEst = BatteryCalculator.estimateRange(eco)
        val heavyEst = BatteryCalculator.estimateRange(fastHeavy)

        assertTrue(ecoEst.safeRemainingKm > heavyEst.safeRemainingKm)
        assertTrue(heavyEst.ecoBonusKm > 0.0)
        assertFalse(ecoEst.isLowBatteryAlert)
    }

    @Test
    fun estimateRange_triggersLowBatteryAlertAtThreshold() {
        val low = BatteryProfile(type = BatteryType.LEAD_ACID, currentSoc = 25)
        val est = BatteryCalculator.estimateRange(low)
        assertTrue(est.isLowBatteryAlert)
        assertTrue(est.warningHi?.isNotBlank() == true)
    }

    @Test
    fun calculateChargePlan_computesWallUnitsCostAndTime() {
        val profile = BatteryProfile(
            type = BatteryType.LFP,
            capacityAh = 105,
            sohPercent = 100,
            chargerAmps = 15,
            electricityRateInr = 8.0,
            currentSoc = 20
        )
        val plan = BatteryCalculator.calculateChargePlan(profile, 80)
        assertEquals(63.0, plan.ahToAdd, 0.1)
        assertTrue(plan.wallKwh > 3.0)
        assertEquals(plan.wallKwh * 8.0, plan.costInr, 0.01)
        assertTrue(plan.estimatedMinutes > 200)
    }

    @Test
    fun classifySpeed_matchesEcoZones() {
        assertEquals(SpeedZone.IDLE, BatteryCalculator.classifySpeed(0f))
        assertEquals(SpeedZone.ECO, BatteryCalculator.classifySpeed(20f))
        assertEquals(SpeedZone.MODERATE, BatteryCalculator.classifySpeed(24f))
        assertEquals(SpeedZone.HIGH, BatteryCalculator.classifySpeed(29f))
    }

    @Test
    fun formatCountdown_formatsHhMmSs() {
        assertEquals("01:02:05", BatteryCalculator.formatCountdown(3725L))
        assertEquals("00:00:00", BatteryCalculator.formatCountdown(-10L))
    }
}
