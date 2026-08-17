package com.example.model

enum class FlirPalette(val label: String, val code: String, val description: String) {
    IRONBOW("FLIR IRONBOW", "IRON-01", "High-contrast purple to yellow thermal signature"),
    WHITE_HOT("WHITE HOT (IR)", "WH-02", "Tactical infrared grayscale - hot objects glow white"),
    BLACK_HOT("BLACK HOT (IR)", "BH-03", "Inverted infrared grayscale - hot objects appear black"),
    RAINBOW_HC("RAINBOW HIGH-CONTRAST", "RAIN-04", "Scientific rainbow gradient for fine isothermal analysis"),
    ARCTIC("ARCTIC COLD-MAP", "ARC-05", "Cyan-to-gold palette for heat-leak & cool spot inspection")
}

data class ThermalTelemetryData(
    val palette: FlirPalette = FlirPalette.IRONBOW,
    val spotTempC: Float = 36.8f,
    val minTempC: Float = 19.4f,
    val maxTempC: Float = 68.2f,
    val sensorCoreTempC: Float = 38.4f,
    val laserDiodeTempC: Float = 41.2f,
    val ambientTempC: Float = 22.1f,
    val emissivity: Float = 0.95f,
    val emissivityPreset: String = "MATTE COMPOSITE (0.95)",
    val isThermalAlert: Boolean = false,
    val isThermalOverlayActive: Boolean = false
)
