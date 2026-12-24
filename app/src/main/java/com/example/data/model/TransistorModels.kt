package com.example.data.model

enum class TransistorPolarity(val label: String) {
    NPN("NPN"),
    PNP("PNP"),
    NMOS("N-MOSFET"),
    PMOS("P-MOSFET"),
    OPAMP("Op-Amp")
}

enum class TransistorRole(val label: String) {
    SMALL_SIGNAL("Small Signal"),
    LOW_NOISE("Low Noise"),
    DRIVER("Driver / VAS"),
    POWER("Power"),
    OPAMP("Audio IC")
}

enum class RailCompatibility {
    SAFE,
    MARGINAL,
    EXCEEDS_VOLTAGE,
    EXCEEDS_CURRENT,
    EXCEEDS_POWER
}

data class TransistorSpec(
    val partNumber: String,
    val manufacturer: String,
    val polarity: TransistorPolarity,
    val role: TransistorRole,
    val packageType: String,         // TO-92, TO-126, TO-220, TO-247, TO-3, DIP-8
    val pinout: String,              // e.g. "E-B-C", "E-C-B", "B-C-E", "G-D-S", "DUAL"
    val vceoVolts: Double,           // Max Collector-Emitter / Drain-Source voltage (or total supply for opamp)
    val vcboVolts: Double,           // Max Collector-Base voltage
    val icMaxAmps: Double,           // Continuous collector/drain current (A)
    val pdWatts: Double,             // Max power dissipation (W)
    val hfeMin: Int,                 // DC current gain min (or open loop dB for opamp)
    val hfeMax: Int,                 // DC current gain max
    val ftMhz: Double,               // Transition frequency / GBW (MHz)
    val vbeVolts: Double,            // Typical Vbe(on) or Vgs(th)
    val cobPf: Double,               // Output capacitance (pF)
    val tjMaxC: Int,                 // Max junction temp (°C)
    val complementaryPart: String?,  // Complementary PNP/NPN pair
    val notes: String,
    val datasheetUrl: String,        // Verified manufacturer / distributor datasheet URL
    val aliases: String              // Comma-separated quick cross references
)

data class SubstitutionCandidate(
    val candidate: TransistorSpec,
    val score: Int,                  // 0 - 100 compatibility score
    val isDropInPinout: Boolean,
    val badges: List<String>,
    val deltaVceo: Double,
    val deltaIc: Double,
    val deltaPd: Double,
    val deltaFt: Double
)

data class SavedDesignSummary(
    val id: Long,
    val customName: String,
    val presetId: String,
    val topology: CircuitTopology,
    val supplyVoltage: Double,
    val loadOhms: Double,
    val inputMvRms: Double,
    val targetGainDb: Double,
    val inputCapUf: Double,
    val outputCapUf: Double,
    val compCapPf: Double,
    val quiescentMa: Double,
    val primaryTransistor: String,
    val savedAtMillis: Long
)
