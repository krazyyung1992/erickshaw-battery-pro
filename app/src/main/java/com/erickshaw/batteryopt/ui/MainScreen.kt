package com.erickshaw.batteryopt.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ElectricRickshaw
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.erickshaw.batteryopt.core.BatteryCalculator
import com.erickshaw.batteryopt.core.BatteryProfile
import com.erickshaw.batteryopt.core.BatteryType
import com.erickshaw.batteryopt.core.ChargeTimerState
import com.erickshaw.batteryopt.core.DailyLogEntry
import com.erickshaw.batteryopt.core.MaintenanceTask
import com.erickshaw.batteryopt.core.PassengerLoad
import com.erickshaw.batteryopt.core.RoadType
import com.erickshaw.batteryopt.core.SpeedZone
import com.erickshaw.batteryopt.core.tr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onRequestGpsStart: () -> Unit
) {
    val profile by viewModel.profile.collectAsState()
    val logs by viewModel.logs.collectAsState()
    val maintenance by viewModel.maintenance.collectAsState()
    val timerState by viewModel.timerState.collectAsState()
    val liveSpeed by viewModel.liveSpeedKmh.collectAsState()
    val gpsActive by viewModel.isGpsActive.collectAsState()

    val hi = profile.isHinglish
    var tab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        containerColor = EvBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = EvBg),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.ElectricRickshaw,
                            contentDescription = null,
                            tint = EvMint,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "E-Rickshaw Battery Pro",
                                color = EvText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            )
                            Text(
                                text = "${profile.type.shortName} • ${profile.capacityAh}Ah",
                                color = EvMuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                },
                actions = {
                    TextButton(onClick = viewModel::toggleLanguage) {
                        Icon(Icons.Rounded.Translate, contentDescription = null, tint = EvMint, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (hi) "HI" else "EN", color = EvMint, fontWeight = FontWeight.Bold)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = EvCard, tonalElevation = 0.dp) {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.Rounded.Speed, null) },
                    label = { Text(tr(hi, "Range", "Range")) },
                    colors = navColors()
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Rounded.BatteryChargingFull, null) },
                    label = { Text(tr(hi, "Charge", "Charge")) },
                    colors = navColors()
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    icon = { Icon(Icons.Rounded.AccountBalanceWallet, null) },
                    label = { Text(tr(hi, "Kamai", "Profit")) },
                    colors = navColors()
                )
                NavigationBarItem(
                    selected = tab == 3,
                    onClick = { tab = 3 },
                    icon = { Icon(Icons.Rounded.HealthAndSafety, null) },
                    label = { Text(tr(hi, "Health", "Health")) },
                    colors = navColors()
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                0 -> RangeTab(
                    profile = profile,
                    liveSpeed = liveSpeed,
                    gpsActive = gpsActive,
                    onToggleGps = {
                        if (gpsActive) viewModel.stopGpsSpeedometer() else onRequestGpsStart()
                    },
                    viewModel = viewModel
                )

                1 -> ChargeTab(
                    profile = profile,
                    timerState = timerState,
                    viewModel = viewModel
                )

                2 -> ProfitLogTab(
                    profile = profile,
                    logs = logs,
                    onAddLog = viewModel::addDailyLog,
                    onDeleteLog = viewModel::deleteLog
                )

                3 -> HealthTab(
                    profile = profile,
                    tasks = maintenance,
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
private fun RangeTab(
    profile: BatteryProfile,
    liveSpeed: Float,
    gpsActive: Boolean,
    onToggleGps: () -> Unit,
    viewModel: MainViewModel
) {
    val hi = profile.isHinglish
    val estimate = remember(profile) { BatteryCalculator.estimateRange(profile) }
    val socColor = when {
        profile.currentSoc <= profile.type.minSafeSoc -> EvRed
        profile.currentSoc <= 50 -> EvAmber
        else -> EvMint
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Battery Gauge + Safe Range Card
        Card(
            colors = CardDefaults.cardColors(containerColor = EvCard),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, socColor.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(116.dp)) {
                        Canvas(modifier = Modifier.size(112.dp)) {
                            val stroke = 12.dp.toPx()
                            drawArc(
                                color = EvSurface,
                                startAngle = 135f,
                                sweepAngle = 270f,
                                useCenter = false,
                                style = Stroke(stroke, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = socColor,
                                startAngle = 135f,
                                sweepAngle = 270f * (profile.currentSoc / 100f),
                                useCenter = false,
                                style = Stroke(stroke, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${profile.currentSoc}%",
                                color = socColor,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${String.format(Locale.US, "%.1f", profile.currentVoltage)} V",
                                color = EvText,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Spacer(Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = tr(hi, "Safe Bachi Hui Range", "Safe Remaining Range"),
                            color = EvMuted,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "${String.format(Locale.US, "%.1f", estimate.safeRemainingKm)} km",
                            color = EvText,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = tr(
                                hi,
                                "Max Reserve tak: ${String.format(Locale.US, "%.1f", estimate.maxRemainingKm)} km",
                                "Absolute max: ${String.format(Locale.US, "%.1f", estimate.maxRemainingKm)} km"
                            ),
                            color = EvMuted,
                            fontSize = 11.sp
                        )
                        Surface(
                            color = EvGreen.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "₹${String.format(Locale.US, "%.2f", estimate.costPerKmInr)}/km • ${estimate.effectiveWhPerKm.roundToInt()} Wh/km",
                                color = EvMint,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = tr(hi, "Battery % ya Meter Voltage set karein:", "Adjust Battery % or Meter Voltage:"),
                    color = EvMuted,
                    fontSize = 12.sp
                )
                Slider(
                    value = profile.currentSoc.toFloat(),
                    onValueChange = { viewModel.setSoc(it.roundToInt()) },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(thumbColor = socColor, activeTrackColor = socColor)
                )

                val minV = if (profile.type == BatteryType.LEAD_ACID) 45.5f else 48.0f
                val maxV = if (profile.type == BatteryType.LEAD_ACID) 51.0f else 55.0f
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(tr(hi, "Meter Voltage (Resting)", "Resting Voltage"), color = EvMuted, fontSize = 11.sp)
                    Text("${String.format(Locale.US, "%.1f", profile.currentVoltage)} V", color = EvMint, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = profile.currentVoltage.toFloat().coerceIn(minV, maxV),
                    onValueChange = { viewModel.setVoltage(it.toDouble()) },
                    valueRange = minV..maxV,
                    colors = SliderDefaults.colors(thumbColor = EvMint, activeTrackColor = EvGreen)
                )
            }
        }

        // Warning Banner
        val warning = tr(hi, estimate.warningHi.orEmpty(), estimate.warningEn.orEmpty())
        if (warning.isNotBlank()) {
            Surface(
                color = if (estimate.isLowBatteryAlert) Color(0xFF3A161B) else Color(0xFF332609),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (estimate.isLowBatteryAlert) EvRed else EvAmber),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = if (estimate.isLowBatteryAlert) EvRed else EvAmber
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(text = warning, color = EvText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }

        // Live GPS Eco Speedometer
        val zone = BatteryCalculator.classifySpeed(liveSpeed)
        val zoneColor = when (zone) {
            SpeedZone.ECO -> EvMint
            SpeedZone.MODERATE -> EvAmber
            SpeedZone.HIGH -> EvRed
            SpeedZone.IDLE -> EvMuted
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = EvCard),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, EvBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(tr(hi, "Live GPS Eco Speedometer", "Live GPS Eco Speedometer"), color = EvMuted, fontSize = 12.sp)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${liveSpeed.roundToInt()}",
                            color = zoneColor,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("km/h", color = EvMuted, fontSize = 13.sp, modifier = Modifier.padding(bottom = 5.dp))
                    }
                    Text(
                        text = tr(hi, zone.labelHi, zone.labelEn),
                        color = zoneColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Button(
                    onClick = onToggleGps,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (gpsActive) EvRed else EvGreen
                    )
                ) {
                    Icon(if (gpsActive) Icons.Rounded.GpsOff else Icons.Rounded.GpsFixed, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (gpsActive) tr(hi, "Band", "Stop") else tr(hi, "GPS On", "Start GPS"), fontWeight = FontWeight.Bold)
                }
            }
        }

        // Load, Road & Target Speed Tuning
        Card(
            colors = CardDefaults.cardColors(containerColor = EvCard),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, EvBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr(hi, "Sawari aur Sadak Select Karein", "Passenger Load & Road"), color = EvText, fontWeight = FontWeight.Bold)

                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PassengerLoad.entries.forEach { load ->
                        FilterChip(
                            selected = profile.passengerLoad == load,
                            onClick = { viewModel.setPassengerLoad(load) },
                            label = { Text(tr(hi, load.labelHi, load.labelEn), fontSize = 12.sp) },
                            colors = chipColors()
                        )
                    }
                }

                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RoadType.entries.forEach { road ->
                        FilterChip(
                            selected = profile.roadType == road,
                            onClick = { viewModel.setRoadType(road) },
                            label = { Text(tr(hi, road.labelHi, road.labelEn), fontSize = 12.sp) },
                            colors = chipColors()
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(tr(hi, "Chalane ki Speed (Eco: 18–22)", "Target Speed (Eco: 18–22)"), color = EvMuted, fontSize = 12.sp)
                    Text("${profile.targetSpeedKmh} km/h", color = if (profile.targetSpeedKmh <= 22) EvMint else EvAmber, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = profile.targetSpeedKmh.toFloat(),
                    onValueChange = { viewModel.setTargetSpeed(it.roundToInt()) },
                    valueRange = 12f..32f,
                    colors = SliderDefaults.colors(
                        thumbColor = if (profile.targetSpeedKmh <= 22) EvMint else EvAmber,
                        activeTrackColor = if (profile.targetSpeedKmh <= 22) EvMint else EvAmber
                    )
                )
            }
        }
    }
}

@Composable
private fun ChargeTab(
    profile: BatteryProfile,
    timerState: ChargeTimerState,
    viewModel: MainViewModel
) {
    val hi = profile.isHinglish
    var targetSoc by rememberSaveable(profile.type) { mutableIntStateOf(profile.type.recommendedDailyMaxSoc) }
    val plan = remember(profile, targetSoc) { BatteryCalculator.calculateChargePlan(profile, targetSoc) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (timerState.isRunning) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E2B22)),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.5.dp, EvMint),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.Alarm, null, tint = EvYellow, modifier = Modifier.size(34.dp))
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = tr(hi, "Overcharge Protection Alarm ON", "Overcharge Cut-Off Timer Active"),
                        color = EvMint,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = BatteryCalculator.formatCountdown(timerState.remainingSeconds),
                        color = EvText,
                        fontSize = 40.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = tr(
                            hi,
                            "Target: ${timerState.targetSoc}% • Est. ₹${String.format(Locale.US, "%.1f", timerState.estimatedCostInr)}",
                            "Target: ${timerState.targetSoc}% • Est. ₹${String.format(Locale.US, "%.1f", timerState.estimatedCostInr)}"
                        ),
                        color = EvMuted,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = viewModel::stopChargeTimer,
                        colors = ButtonDefaults.buttonColors(containerColor = EvRed),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Stop, null)
                        Spacer(Modifier.width(6.dp))
                        Text(tr(hi, "Alarm Band Karein", "Stop Timer"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = EvCard),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, EvBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(tr(hi, "Smart Charging Calculator", "Smart Charging Planner"), color = EvText, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    text = tr(
                        hi,
                        "Abhi: ${profile.currentSoc}% → Target: $targetSoc% (Charger: ${profile.chargerAmps}A)",
                        "Current: ${profile.currentSoc}% → Target: $targetSoc% (Charger: ${profile.chargerAmps}A)"
                    ),
                    color = EvMuted,
                    fontSize = 13.sp
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(80, 85, 100).forEach { pct ->
                        FilterChip(
                            selected = targetSoc == pct,
                            onClick = { targetSoc = pct },
                            label = { Text(if (pct == 80) "80% Eco" else if (pct == 85) "85% Daily" else "100% Full") },
                            colors = chipColors()
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatBox(
                        title = tr(hi, "Charge Time", "Charge Time"),
                        value = BatteryCalculator.formatDuration(plan.estimatedMinutes),
                        color = EvMint,
                        modifier = Modifier.weight(1f)
                    )
                    StatBox(
                        title = tr(hi, "Bijli Units", "Power Used"),
                        value = "${String.format(Locale.US, "%.2f", plan.wallKwh)} kWh",
                        color = EvYellow,
                        modifier = Modifier.weight(1f)
                    )
                    StatBox(
                        title = tr(hi, "Estimated Bill", "Est. Cost"),
                        value = "₹${String.format(Locale.US, "%.1f", plan.costInr)}",
                        color = EvGreen,
                        modifier = Modifier.weight(1f)
                    )
                }

                Button(
                    onClick = { viewModel.startChargeTimer(targetSoc) },
                    enabled = plan.estimatedMinutes > 0 && !timerState.isRunning,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EvGreen),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Rounded.Alarm, null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        tr(hi, "Cut-Off Alarm Start Karein", "Start Cut-Off Alarm"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                Surface(
                    color = EvSurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = tr(hi, plan.recommendedNoteHi, plan.recommendedNoteEn),
                        color = EvText,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfitLogTab(
    profile: BatteryProfile,
    logs: List<DailyLogEntry>,
    onAddLog: (Double, Double, Double) -> Unit,
    onDeleteLog: (String) -> Unit
) {
    val hi = profile.isHinglish
    var kmInput by remember { mutableStateOf("") }
    var unitsInput by remember { mutableStateOf("") }
    var earnInput by remember { mutableStateOf("") }

    val totalKm = logs.sumOf { it.kmDriven }
    val totalProfit = logs.sumOf { it.netProfitInr }
    val totalSavings = logs.sumOf { it.estimatedFuelSavingsInr }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatBox(tr(hi, "Kul Kamai", "Net Profit"), "₹${totalProfit.roundToInt()}", EvMint, Modifier.weight(1f))
                StatBox(tr(hi, "Petrol Bachat", "Fuel Saved"), "₹${totalSavings.roundToInt()}", EvYellow, Modifier.weight(1f))
                StatBox(tr(hi, "Kul Distance", "Total km"), "${totalKm.roundToInt()} km", EvGreen, Modifier.weight(1f))
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = EvCard),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, EvBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr(hi, "Aaj ka Hisaab Add Karein", "Log Today's Ride"), color = EvText, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = kmInput,
                            onValueChange = { kmInput = it },
                            label = { Text("km") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = fieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = unitsInput,
                            onValueChange = { unitsInput = it },
                            label = { Text("Units") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = fieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = earnInput,
                            onValueChange = { earnInput = it },
                            label = { Text("₹ Earn") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = fieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            val km = kmInput.toDoubleOrNull() ?: 0.0
                            val units = unitsInput.toDoubleOrNull() ?: 0.0
                            val earn = earnInput.toDoubleOrNull() ?: 0.0
                            if (km > 0.0 || earn > 0.0) {
                                onAddLog(km, units, earn)
                                kmInput = ""
                                unitsInput = ""
                                earnInput = ""
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EvGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(tr(hi, "Entry Save Karein", "Save Daily Log"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        items(logs, key = { it.id }) { entry ->
            Card(
                colors = CardDefaults.cardColors(containerColor = EvCard),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, EvBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${entry.dateLabel} • ${String.format(Locale.US, "%.1f", entry.kmDriven)} km",
                            color = EvText,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Bill: ₹${String.format(Locale.US, "%.1f", entry.chargeCostInr)} (${String.format(Locale.US, "%.2f", entry.costPerKmInr)}/km) • ${entry.whPerKm.roundToInt()} Wh/km",
                            color = EvMuted,
                            fontSize = 11.sp
                        )
                        Text(
                            "Net Profit: ₹${String.format(Locale.US, "%.0f", entry.netProfitInr)}",
                            color = EvMint,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    IconButton(onClick = { onDeleteLog(entry.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = EvMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthTab(
    profile: BatteryProfile,
    tasks: List<MaintenanceTask>,
    viewModel: MainViewModel
) {
    val hi = profile.isHinglish
    val relevantTasks = tasks.filter { it.batteryType == null || it.batteryType == profile.type }
    val healthColor = when {
        profile.sohPercent >= 85 -> EvMint
        profile.sohPercent >= 70 -> EvAmber
        else -> EvRed
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = EvCard),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, EvBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(tr(hi, "Battery Setup & Health", "Battery Setup & Health"), color = EvText, fontWeight = FontWeight.Bold, fontSize = 16.sp)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BatteryType.entries.forEach { t ->
                        FilterChip(
                            selected = profile.type == t,
                            onClick = { viewModel.setBatteryType(t) },
                            label = { Text(if (t == BatteryType.LEAD_ACID) "Lead-Acid 4×12V" else "Lithium LiFePO4") },
                            colors = chipColors()
                        )
                    }
                }

                Text(tr(hi, "Battery Capacity (Ah): ${profile.capacityAh} Ah", "Battery Capacity: ${profile.capacityAh} Ah"), color = EvMuted, fontSize = 12.sp)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(90, 100, 105, 120, 130, 140, 150).forEach { ah ->
                        FilterChip(
                            selected = profile.capacityAh == ah,
                            onClick = { viewModel.setCapacityAh(ah) },
                            label = { Text("${ah}Ah", fontSize = 11.sp) },
                            colors = chipColors()
                        )
                    }
                }

                Text(tr(hi, "Charger Output: ${profile.chargerAmps}A", "Charger Current: ${profile.chargerAmps}A"), color = EvMuted, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10, 12, 15, 18, 20).forEach { amp ->
                        FilterChip(
                            selected = profile.chargerAmps == amp,
                            onClick = { viewModel.setChargerAmps(amp) },
                            label = { Text("${amp}A", fontSize = 11.sp) },
                            colors = chipColors()
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(tr(hi, "Bijli Rate: ₹${String.format(Locale.US, "%.1f", profile.electricityRateInr)}/unit", "Tariff: ₹${String.format(Locale.US, "%.1f", profile.electricityRateInr)}/unit"), color = EvMuted, fontSize = 12.sp)
                    Text("SOH: ${profile.sohPercent}%", color = healthColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Slider(
                    value = profile.electricityRateInr.toFloat(),
                    onValueChange = { viewModel.setElectricityRate(it.toDouble()) },
                    valueRange = 4f..16f,
                    colors = SliderDefaults.colors(thumbColor = EvYellow, activeTrackColor = EvYellow)
                )
                LinearProgressIndicator(
                    progress = { profile.sohPercent / 100f },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = healthColor,
                    trackColor = EvSurface
                )
                Slider(
                    value = profile.sohPercent.toFloat(),
                    onValueChange = { viewModel.setSohPercent(it.roundToInt()) },
                    valueRange = 50f..100f,
                    colors = SliderDefaults.colors(thumbColor = healthColor, activeTrackColor = healthColor)
                )
            }
        }

        Text(
            text = tr(hi, "Maintenance Checklist (Life Badhane ke Liye)", "Maintenance Checklist"),
            color = EvText,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )

        relevantTasks.forEach { task ->
            val daysSince = if (task.lastDoneMs > 0L) {
                ((System.currentTimeMillis() - task.lastDoneMs) / (1000L * 60 * 60 * 24)).toInt()
            } else {
                task.intervalDays
            }
            val isDue = task.lastDoneMs == 0L || daysSince >= task.intervalDays
            val statusText = when {
                task.lastDoneMs == 0L -> tr(hi, "Check karein", "Due now")
                isDue -> tr(hi, "Due ($daysSince din pehle)", "Due ($daysSince d ago)")
                else -> tr(hi, "OK • Agla ${task.intervalDays - daysSince} din baad", "OK • Next in ${task.intervalDays - daysSince}d")
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = EvCard),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (isDue) EvAmber.copy(alpha = 0.6f) else EvBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(tr(hi, task.titleHi, task.titleEn), color = EvText, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        Surface(
                            color = (if (isDue) EvAmber else EvGreen).copy(alpha = 0.18f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = statusText,
                                color = if (isDue) EvAmber else EvMint,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(tr(hi, task.detailHi, task.detailEn), color = EvMuted, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val lastLabel = if (task.lastDoneMs > 0L) {
                            SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(task.lastDoneMs))
                        } else {
                            "—"
                        }
                        Text(tr(hi, "Pichli baar: $lastLabel", "Last done: $lastLabel"), color = EvMuted, fontSize = 11.sp)
                        OutlinedButton(
                            onClick = { viewModel.markMaintenanceDone(task.id) },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = EvMint, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr(hi, "Ho Gaya", "Mark Done"), color = EvMint, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBox(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        color = EvSurface,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, color = EvMuted, fontSize = 10.sp, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text(value, color = color, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, maxLines = 1)
        }
    }
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = EvGreen.copy(alpha = 0.25f),
    selectedLabelColor = EvMint
)

@Composable
private fun navColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = EvMint,
    selectedTextColor = EvMint,
    indicatorColor = EvGreen.copy(alpha = 0.22f),
    unselectedIconColor = EvMuted,
    unselectedTextColor = EvMuted
)

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = EvMint,
    unfocusedBorderColor = EvBorder,
    focusedTextColor = EvText,
    unfocusedTextColor = EvText,
    focusedLabelColor = EvMint,
    unfocusedLabelColor = EvMuted
)
