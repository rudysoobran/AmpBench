package com.example.data.model

enum class CircuitTopology(
    val shortName: String,
    val displayName: String,
    val isDualSupply: Boolean,
    val defaultParts: List<String>
) {
    CLASS_A_CE(
        shortName = "Class-A CE",
        displayName = "Class-A Common Emitter Preamp",
        isDualSupply = false,
        defaultParts = listOf("BC547B", "2N3904", "KSC1845")
    ),
    CLASS_AB_PUSH_PULL(
        shortName = "Class-AB",
        displayName = "Class-AB Push-Pull Power Amp",
        isDualSupply = true,
        defaultParts = listOf("2SC5200", "2SA1943", "MJE340", "BC557B")
    ),
    JLH_CLASS_A(
        shortName = "JLH 1969",
        displayName = "JLH Hood Class-A Power Amp",
        isDualSupply = false,
        defaultParts = listOf("2N3055", "BD139", "2N5401")
    ),
    OPAMP_GAIN(
        shortName = "CMoy / OpAmp",
        displayName = "Dual-Rail Op-Amp Headphone Amp",
        isDualSupply = true,
        defaultParts = listOf("NE5532", "OPA2134")
    ),
    DIFF_PAIR(
        shortName = "Diff Pair",
        displayName = "Long-Tailed Differential Input",
        isDualSupply = true,
        defaultParts = listOf("KSA992", "2N5401", "BC557B")
    )
}

data class CircuitParameters(
    val id: String,
    val name: String,
    val topology: CircuitTopology,
    val description: String,
    val supplyVoltage: Double,        // +Vcc for single supply, or |±V| per rail for dual supply
    val minSupplyVoltage: Double,
    val maxSupplyVoltage: Double,
    val loadOhms: Double,             // Speaker or load impedance
    val inputMvRms: Double,           // Input signal amplitude in mVrms
    val targetGainDb: Double,         // Target closed-loop or midband gain in dB
    val inputCapUf: Double,           // Input coupling capacitor Cin (µF)
    val outputCapUf: Double,          // Output/bypass capacitor Cout or Ce (µF)
    val compCapPf: Double,            // Miller/HF compensation cap Cdom (pF)
    val quiescentMa: Double,          // Quiescent current Iq (mA)
    val primaryTransistor: String     // Main active part number
)

data class FrequencyPoint(
    val frequencyHz: Double,
    val gainDb: Double,
    val phaseDeg: Double
)

enum class PartCategory {
    RESISTOR,
    CAPACITOR,
    TRANSISTOR
}

enum class AlertSeverity {
    OK,
    WARNING,
    CRITICAL
}

data class SafetyAlert(
    val title: String,
    val detail: String,
    val severity: AlertSeverity
)

data class RecommendedComponent(
    val designator: String,           // e.g., R1, Rc, Cin, Cout
    val role: String,                 // e.g., "Input Coupling", "Collector Load"
    val category: PartCategory,
    val exactLabel: String,           // e.g., "4.62 kΩ"
    val standardLabel: String,        // e.g., "4.7 kΩ (E24)"
    val rating: String,               // e.g., "½W 1% Metal Film" or "50V Nichicon"
    val errorPercent: Double,         // Difference between exact and standard E24
    val canApplyToSlider: Boolean = false,
    val suggestedValue: Double? = null
)

data class SchematicNode(
    val id: String,
    val label: String,
    val voltageText: String,
    val isWarning: Boolean = false
)

data class CircuitAnalysisResult(
    val midbandGainDb: Double,
    val voltageGainLinear: Double,
    val lowCutoffHz: Double,
    val highCutoffHz: Double,
    val outputRmsWatts: Double,
    val maxUnclippedWatts: Double,
    val outputVpp: Double,
    val maxUnclippedVpp: Double,
    val isClipping: Boolean,
    val clippingHeadroomPercent: Double,
    val dissipationWatts: Double,
    val efficiencyPercent: Double,
    val requiredVceo: Double,
    val requiredIcAmps: Double,
    val inputImpedanceOhms: Double,
    val outputImpedanceOhms: Double,
    val biasVbVolts: Double,
    val biasVeVolts: Double,
    val biasVcVolts: Double,
    val frequencyCurve: List<FrequencyPoint>,
    val recommendations: List<RecommendedComponent>,
    val schematicNodes: List<SchematicNode>,
    val alerts: List<SafetyAlert>
)
