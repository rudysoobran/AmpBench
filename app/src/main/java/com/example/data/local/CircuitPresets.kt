package com.example.data.local

import com.example.data.model.CircuitParameters
import com.example.data.model.CircuitTopology

object CircuitPresets {
    val all: List<CircuitParameters> = listOf(
        CircuitParameters(
            id = "class_a_ce",
            name = "Class-A CE Preamp",
            topology = CircuitTopology.CLASS_A_CE,
            description = "Classic single-ended voltage-divider biased common-emitter stage with emitter bypass and RC coupling.",
            supplyVoltage = 12.0,
            minSupplyVoltage = 5.0,
            maxSupplyVoltage = 45.0,
            loadOhms = 10000.0,
            inputMvRms = 100.0,
            targetGainDb = 24.0,
            inputCapUf = 4.7,
            outputCapUf = 22.0,
            compCapPf = 100.0,
            quiescentMa = 4.0,
            primaryTransistor = "BC547B"
        ),
        CircuitParameters(
            id = "class_ab_pp",
            name = "Class-AB Push-Pull",
            topology = CircuitTopology.CLASS_AB_PUSH_PULL,
            description = "Dual-rail complementary BJT power amplifier with differential input, VAS, Vbe multiplier, and emitter-follower output.",
            supplyVoltage = 35.0, // ±35V split rails
            minSupplyVoltage = 12.0,
            maxSupplyVoltage = 80.0,
            loadOhms = 8.0,
            inputMvRms = 775.0,
            targetGainDb = 26.0,
            inputCapUf = 4.7,
            outputCapUf = 47.0,
            compCapPf = 100.0,
            quiescentMa = 45.0,
            primaryTransistor = "2SC5200"
        ),
        CircuitParameters(
            id = "jlh_1969",
            name = "JLH 1969 Class-A",
            topology = CircuitTopology.JLH_CLASS_A,
            description = "Iconic John Linsley Hood 4-transistor pure Class-A amplifier with capacitive speaker coupling and warm harmonic profile.",
            supplyVoltage = 27.0,
            minSupplyVoltage = 12.0,
            maxSupplyVoltage = 42.0,
            loadOhms = 8.0,
            inputMvRms = 500.0,
            targetGainDb = 20.0,
            inputCapUf = 10.0,
            outputCapUf = 2200.0,
            compCapPf = 47.0,
            quiescentMa = 1200.0,
            primaryTransistor = "2N3055"
        ),
        CircuitParameters(
            id = "opamp_cmoy",
            name = "CMoy / Op-Amp",
            topology = CircuitTopology.OPAMP_GAIN,
            description = "Clean dual-supply non-inverting audio op-amp gain stage ideal for line preamps and studio headphones.",
            supplyVoltage = 15.0, // ±15V split rails
            minSupplyVoltage = 4.5,
            maxSupplyVoltage = 22.0,
            loadOhms = 32.0,
            inputMvRms = 300.0,
            targetGainDb = 14.0,
            inputCapUf = 1.0,
            outputCapUf = 100.0,
            compCapPf = 47.0,
            quiescentMa = 6.0,
            primaryTransistor = "NE5532"
        ),
        CircuitParameters(
            id = "diff_pair",
            name = "Long-Tailed Diff",
            topology = CircuitTopology.DIFF_PAIR,
            description = "Low-distortion dual-rail differential input pair with constant-current tail bias for power amp front-ends.",
            supplyVoltage = 24.0, // ±24V split rails
            minSupplyVoltage = 9.0,
            maxSupplyVoltage = 60.0,
            loadOhms = 10000.0,
            inputMvRms = 200.0,
            targetGainDb = 28.0,
            inputCapUf = 2.2,
            outputCapUf = 47.0,
            compCapPf = 68.0,
            quiescentMa = 2.0,
            primaryTransistor = "KSA992"
        )
    )

    fun byId(id: String): CircuitParameters = all.firstOrNull { it.id == id } ?: all.first()
}
