package com.erickshaw.batteryopt

import com.erickshaw.batteryopt.core.DailyLogEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyLogEntryTest {

    @Test
    fun profitAndEfficiencyMetrics_calculateProperly() {
        val log = DailyLogEntry(
            id = "d1",
            dateLabel = "30 Dec",
            timestampMs = 1L,
            kmDriven = 90.0,
            unitsKwh = 5.4,
            chargeCostInr = 43.2,
            earningsInr = 950.0
        )

        assertEquals(906.8, log.netProfitInr, 0.01)
        assertEquals(0.48, log.costPerKmInr, 0.01)
        assertEquals(60.0, log.whPerKm, 0.01)
        assertTrue(log.estimatedFuelSavingsInr > 290.0)
    }
}
