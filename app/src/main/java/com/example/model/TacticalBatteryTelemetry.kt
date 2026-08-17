package com.example.model

enum class PowerProfile(
    val label: String,
    val code: String,
    val powerWatts: Float,
    val description: String,
    val maxFps: Float,
    val laserPowerLimitPct: Int
) {
    MAX_PERFORMANCE(
        label = "TACTICAL ULTRA (MAX)",
        code = "PWR-ULTRA",
        powerWatts = 42.0f,
        description = "30 FPS LiDAR + Active Thermal Turbofan + 100% Laser Power",
        maxFps = 30f,
        laserPowerLimitPct = 100
    ),
    BALANCED_C2(
        label = "BALANCED C2 RECON",
        code = "PWR-BAL",
        powerWatts = 21.5f,
        description = "20 FPS LiDAR + Intelligent Thermal Duty Cycle + 85% Laser",
        maxFps = 20f,
        laserPowerLimitPct = 85
    ),
    ECO_SURVEILLANCE(
        label = "SURVEILLANCE ECO",
        code = "PWR-ECO",
        powerWatts = 8.2f,
        description = "10 FPS Decimated Point Stream + Low Noise Gating",
        maxFps = 10f,
        laserPowerLimitPct = 50
    ),
    STEALTH_STANDBY(
        label = "STEALTH STANDBY",
        code = "PWR-STH",
        powerWatts = 3.1f,
        description = "Passive Telemetry Beacon & SATCOM Sync Only",
        maxFps = 2f,
        laserPowerLimitPct = 10
    )
}

data class BatteryCellInfo(
    val cellId: Int,
    val voltageV: Float,
    val balanceDeltaMv: Float,
    val isBalanced: Boolean = true
)

data class BatteryPackTelemetry(
    val packStateOfChargePercent: Int = 94,
    val packVoltageV: Float = 14.82f, // 4S Li-Ion nominal 14.8V
    val dischargeCurrentAmps: Float = 1.84f,
    val activePowerWatts: Float = 27.2f,
    val temperatureC: Float = 31.4f,
    val remainingTimeMinutes: Int = 265,
    val healthPercent: Int = 98,
    val cycleCount: Int = 47,
    val cellVoltages: List<BatteryCellInfo> = listOf(
        BatteryCellInfo(1, 3.71f, 2f),
        BatteryCellInfo(2, 3.70f, -8f),
        BatteryCellInfo(3, 3.71f, 2f),
        BatteryCellInfo(4, 3.70f, -8f)
    ),
    val powerProfile: PowerProfile = PowerProfile.BALANCED_C2,
    val isCharging: Boolean = false,
    val isHotSwappableBayActive: Boolean = true,
    val systemDeviceBatteryPercent: Int = 95,
    val systemDeviceVoltageMv: Int = 4150,
    val systemDeviceTempC: Float = 29.5f,
    val systemChargingStatus: String = "DISCHARGING (BATTERY POWER)",
    val systemHealthStatus: String = "GOOD // 100% LIFE"
)
