package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CompassCalibration
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.PowerProfile
import com.example.ui.components.MetricDisplayBox
import com.example.ui.components.TacticalBadge
import com.example.ui.components.TacticalButton
import com.example.ui.components.TacticalCard
import com.example.ui.components.TacticalHeaderTape
import com.example.ui.components.TacticalOutlinedButton
import com.example.ui.theme.LatticeAmber
import com.example.ui.theme.LatticeBlack
import com.example.ui.theme.LatticeBorder
import com.example.ui.theme.LatticeCard
import com.example.ui.theme.LatticeCyan
import com.example.ui.theme.LatticeEmerald
import com.example.ui.theme.LatticeRed
import com.example.ui.theme.LatticeSurface
import com.example.ui.theme.LatticeTextMuted
import com.example.ui.theme.LatticeTextPrimary
import com.example.ui.theme.LatticeTextSecondary
import com.example.ui.viewmodel.TacticalViewModel
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DiagnosticsScreen(
    viewModel: TacticalViewModel,
    modifier: Modifier = Modifier
) {
    val telemetry by viewModel.scannerTelemetry.collectAsStateWithLifecycle()
    val connState by viewModel.scannerConnection.collectAsStateWithLifecycle()
    val battery by viewModel.batteryTelemetry.collectAsStateWithLifecycle()
    val thermalTelemetry by viewModel.thermalTelemetry.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LatticeBlack)
    ) {
        TacticalHeaderTape(
            title = "TACTICAL TELEMETRY & HARDWARE DIAGNOSTICS",
            subtitle = "BATTERY: ${battery.packStateOfChargePercent}% (${battery.packVoltageV}V) // FLIR TEMP: %.1f°C".format(Locale.US, thermalTelemetry.spotTempC),
            badgeText = connState.label,
            badgeColor = Color(connState.colorHex)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. Tactical Battery Monitor (4S Li-Ion Telemetry & Power Management)
            TacticalCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = if (battery.packStateOfChargePercent > 20) LatticeBorder else LatticeRed
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (battery.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryFull,
                                contentDescription = null,
                                tint = if (battery.packStateOfChargePercent > 25) LatticeEmerald else LatticeRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "4S LI-ION TACTICAL BATTERY TELEMETRY",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = LatticeCyan
                            )
                        }
                        TacticalBadge(
                            text = if (battery.isCharging) "CHARGING" else "HEALTH: ${battery.healthPercent}% [${battery.packStateOfChargePercent}%]",
                            color = if (battery.packStateOfChargePercent > 20) LatticeEmerald else LatticeRed
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Primary Pack Metrics
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MetricDisplayBox(
                            label = "PACK VOLTAGE",
                            value = "%.2f".format(Locale.US, battery.packVoltageV),
                            unit = "V",
                            accentColor = LatticeEmerald,
                            subValue = "4S 14.8V NOM",
                            modifier = Modifier.weight(1f)
                        )
                        MetricDisplayBox(
                            label = "CURRENT DRAW",
                            value = "%.2f".format(Locale.US, battery.dischargeCurrentAmps),
                            unit = "A",
                            accentColor = LatticeAmber,
                            subValue = "%.1f WATT".format(Locale.US, battery.activePowerWatts),
                            modifier = Modifier.weight(1f)
                        )
                        MetricDisplayBox(
                            label = "EST. RUNTIME",
                            value = "${battery.remainingTimeMinutes / 60}h ${battery.remainingTimeMinutes % 60}m",
                            accentColor = LatticeCyan,
                            subValue = "${battery.cycleCount} CYCLES",
                            modifier = Modifier.weight(1f)
                        )
                        MetricDisplayBox(
                            label = "PACK TEMP",
                            value = "%.1f".format(Locale.US, battery.temperatureC),
                            unit = "°C",
                            accentColor = if (battery.temperatureC > 40f) LatticeRed else LatticeEmerald,
                            subValue = "SYSTEM: ${battery.systemHealthStatus}",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Individual 4S Cell Balancing Telemetry
                    Text(
                        text = "INDIVIDUAL CELL VOLTAGE BALANCER (4S CONFIGURATION):",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        color = LatticeTextMuted
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        battery.cellVoltages.forEach { cell ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(LatticeBlack, RoundedCornerShape(2.dp))
                                    .border(1.dp, LatticeBorder, RoundedCornerShape(2.dp))
                                    .padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "CELL 0${cell.cellId}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 8.sp,
                                    color = LatticeTextSecondary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "%.3fV".format(Locale.US, cell.voltageV),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (cell.isBalanced) LatticeEmerald else LatticeAmber
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (cell.isBalanced) "BALANCED" else "Δ-WARN",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 7.sp,
                                    color = if (cell.isBalanced) LatticeEmerald else LatticeAmber
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Power Profile Modes Selection
                    Text(
                        text = "TACTICAL C2 POWER PROFILES:",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        color = LatticeTextMuted
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PowerProfile.values().forEach { profile ->
                            val isSel = battery.powerProfile == profile
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(
                                        if (isSel) LatticeCyan.copy(alpha = 0.25f) else LatticeBlack,
                                        RoundedCornerShape(2.dp)
                                    )
                                    .border(1.dp, if (isSel) LatticeCyan else LatticeBorder, RoundedCornerShape(2.dp))
                                    .clickable { viewModel.setPowerProfile(profile) }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = profile.code,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSel) LatticeCyan else LatticeTextPrimary
                                    )
                                    Text(
                                        text = "${profile.powerWatts}W",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 7.sp,
                                        color = LatticeTextSecondary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    TacticalOutlinedButton(
                        text = "FORCE BATTERY RE-POLL // CALIBRATION",
                        icon = Icons.Default.Refresh,
                        onClick = { viewModel.refreshBatteryTelemetry() },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "btn_refresh_battery"
                    )
                }
            }

            // 2. FLIR Thermal Radiometric Matrix
            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.DeviceThermostat,
                                contentDescription = null,
                                tint = LatticeRed,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "FLIR THERMAL RADIOMETRIC SENSOR MATRIX",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = LatticeRed
                            )
                        }
                        TacticalBadge(
                            text = "LWIR 8-14μm",
                            color = LatticeRed
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MetricDisplayBox(
                            label = "SPOT PYROMETER",
                            value = "%.1f".format(Locale.US, thermalTelemetry.spotTempC),
                            unit = "°C",
                            accentColor = LatticeRed,
                            subValue = "TARGET RETICLE",
                            modifier = Modifier.weight(1f)
                        )
                        MetricDisplayBox(
                            label = "CORE DETECTOR",
                            value = "%.1f".format(Locale.US, thermalTelemetry.sensorCoreTempC),
                            unit = "°C",
                            accentColor = LatticeAmber,
                            subValue = "NETD <50mK",
                            modifier = Modifier.weight(1f)
                        )
                        MetricDisplayBox(
                            label = "TEMP RANGE",
                            value = "%.0f - %.0f".format(Locale.US, thermalTelemetry.minTempC, thermalTelemetry.maxTempC),
                            unit = "°C",
                            accentColor = LatticeCyan,
                            subValue = "DYNAMIC AUTO",
                            modifier = Modifier.weight(1f)
                        )
                        MetricDisplayBox(
                            label = "EMISSIVITY",
                            value = "ε=%.2f".format(Locale.US, thermalTelemetry.emissivity),
                            accentColor = LatticeEmerald,
                            subValue = thermalTelemetry.emissivityPreset,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 3. IMU Attitude & Artificial Horizon Gyro
            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        text = "INERTIAL MEASUREMENT UNIT (IMU) ATTITUDE",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = LatticeTextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Artificial Horizon Pitch/Roll Display
                        Box(
                            modifier = Modifier
                                .size(110.dp)
                                .background(LatticeBlack, RoundedCornerShape(55.dp))
                                .border(1.dp, LatticeCyan, RoundedCornerShape(55.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val radius = size.width / 2f
                                val center = Offset(radius, radius)

                                // Crosshairs
                                drawLine(LatticeBorder, Offset(0f, radius), Offset(size.width, radius), 1f)
                                drawLine(LatticeBorder, Offset(radius, 0f), Offset(radius, size.height), 1f)

                                // Roll tilt horizon line
                                val rollRad = telemetry.imuRollDeg * (PI.toFloat() / 180f)
                                val pitchOffset = telemetry.imuPitchDeg * 1.5f
                                val hx1 = center.x - cos(rollRad) * (radius * 0.75f)
                                val hy1 = (center.y + pitchOffset) - sin(rollRad) * (radius * 0.75f)
                                val hx2 = center.x + cos(rollRad) * (radius * 0.75f)
                                val hy2 = (center.y + pitchOffset) + sin(rollRad) * (radius * 0.75f)

                                drawLine(LatticeCyan, Offset(hx1, hy1), Offset(hx2, hy2), 2.5f)
                                drawCircle(LatticeAmber, 3.dp.toPx(), center)
                                drawCircle(LatticeCyan.copy(alpha = 0.3f), radius * 0.8f, center, style = Stroke(1f))
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f).padding(start = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MetricDisplayBox(
                                label = "PITCH (ELEVATION)",
                                value = "%.1f°".format(Locale.US, telemetry.imuPitchDeg),
                                modifier = Modifier.fillMaxWidth()
                            )
                            MetricDisplayBox(
                                label = "ROLL (BANK)",
                                value = "%.1f°".format(Locale.US, telemetry.imuRollDeg),
                                modifier = Modifier.fillMaxWidth()
                            )
                            MetricDisplayBox(
                                label = "YAW (HEADING)",
                                value = "%.1f°".format(Locale.US, telemetry.imuYawDeg),
                                accentColor = LatticeAmber,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // 4. Optical Subsystems Health Grid
            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        text = "OPTICAL & LASER SUBSYSTEM METRICS",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = LatticeTextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MetricDisplayBox(
                            label = "THERMALS",
                            value = "%.1f".format(Locale.US, telemetry.sensorTempC),
                            unit = "°C",
                            accentColor = if (telemetry.sensorTempC > 40f) LatticeRed else LatticeEmerald,
                            subValue = "MAX 55°C",
                            modifier = Modifier.weight(1f)
                        )
                        MetricDisplayBox(
                            label = "LASER DIODE",
                            value = "${telemetry.laserPowerPercent}",
                            unit = "%",
                            accentColor = LatticeAmber,
                            subValue = "VCSEL 850nm",
                            modifier = Modifier.weight(1f)
                        )
                        MetricDisplayBox(
                            label = "CALIBRATION 1σ",
                            value = "±%.3f".format(Locale.US, telemetry.spatialUncertaintyMm),
                            unit = "mm",
                            accentColor = LatticeCyan,
                            subValue = "NOMINAL",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 5. Tactical Haptic Actuator Card
            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                val isHapticsEnabled by viewModel.isHapticsEnabled.collectAsStateWithLifecycle()
                val lastHapticEvent by viewModel.lastHapticEvent.collectAsStateWithLifecycle()
                val lastHapticTimestamp by viewModel.lastHapticTimestamp.collectAsStateWithLifecycle()

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Vibration,
                                contentDescription = null,
                                tint = if (isHapticsEnabled) LatticeCyan else LatticeTextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "TACTICAL HAPTIC FEEDBACK ENGINE",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = LatticeTextSecondary
                            )
                        }
                        TacticalBadge(
                            text = if (isHapticsEnabled) "ARMED // ACTUATOR OK" else "MUTED",
                            color = if (isHapticsEnabled) LatticeEmerald else LatticeTextMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MetricDisplayBox(
                            label = "LAST TACTILE EVENT",
                            value = lastHapticEvent,
                            accentColor = LatticeCyan,
                            subValue = "TIME: $lastHapticTimestamp",
                            modifier = Modifier.weight(1.5f)
                        )
                        MetricDisplayBox(
                            label = "HAPTIC MOTOR",
                            value = if (isHapticsEnabled) "ACTIVE" else "DISABLED",
                            accentColor = if (isHapticsEnabled) LatticeEmerald else LatticeAmber,
                            subValue = "WAVEFORM ENGINE",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    TacticalButton(
                        text = if (isHapticsEnabled) "MUTE TACTILE HAPTICS" else "ENABLE TACTICAL HAPTICS",
                        icon = Icons.Default.Vibration,
                        onClick = { viewModel.setHapticsEnabled(!isHapticsEnabled) },
                        color = if (isHapticsEnabled) LatticeAmber else LatticeCyan,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "btn_toggle_haptics"
                    )
                }
            }

            // 6. Diagnostics Actions & Link Controls
            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        text = "HARDWARE ACTIONS",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = LatticeTextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TacticalOutlinedButton(
                            text = "RUN 9-PT CALIBRATION",
                            icon = Icons.Default.CompassCalibration,
                            onClick = { viewModel.runScannerCalibration() },
                            modifier = Modifier.weight(1f)
                        )
                        TacticalButton(
                            text = if (connState == com.example.model.ScannerConnectionState.DISCONNECTED) "RECONNECT SENSOR" else "DISCONNECT SENSOR",
                            icon = Icons.Default.Power,
                            onClick = { viewModel.toggleScannerConnection() },
                            color = if (connState == com.example.model.ScannerConnectionState.DISCONNECTED) LatticeCyan else LatticeRed,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
