package com.example.domain

import com.example.data.model.AlertSeverity
import com.example.data.model.CircuitAnalysisResult
import com.example.data.model.CircuitParameters
import com.example.data.model.CircuitTopology
import com.example.data.model.FrequencyPoint
import com.example.data.model.PartCategory
import com.example.data.model.RailCompatibility
import com.example.data.model.RecommendedComponent
import com.example.data.model.SafetyAlert
import com.example.data.model.SchematicNode
import com.example.data.model.SubstitutionCandidate
import com.example.data.model.TransistorSpec
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

object CircuitEngine {

    private val E24 = doubleArrayOf(
        1.0, 1.1, 1.2, 1.3, 1.5, 1.6, 1.8, 2.0, 2.2, 2.4, 2.7, 3.0,
        3.3, 3.6, 3.9, 4.3, 4.7, 5.1, 5.6, 6.2, 6.8, 7.5, 8.2, 9.1
    )

    private val E6_CAPS = doubleArrayOf(1.0, 1.5, 2.2, 3.3, 4.7, 6.8)

    data class StandardSnap(val value: Double, val errorPercent: Double)

    fun snapToE24(rawValue: Double): StandardSnap {
        if (rawValue <= 0.0 || rawValue.isNaN() || rawValue.isInfinite()) {
            return StandardSnap(0.0, 0.0)
        }
        val decade = 10.0.pow(kotlin.math.floor(log10(rawValue)))
        val normalized = rawValue / decade
        var best = E24.first() * decade
        var minErr = abs(best - rawValue)
        for (m in E24) {
            val candidate = m * decade
            val err = abs(candidate - rawValue)
            if (err < minErr) {
                minErr = err
                best = candidate
            }
        }
        val nextDecade = 10.0 * decade
        if (abs(nextDecade - rawValue) < minErr) {
            best = nextDecade
        }
        val errPct = ((best - rawValue) / rawValue) * 100.0
        return StandardSnap(best, errPct)
    }

    fun snapCapUf(rawUf: Double): StandardSnap {
        if (rawUf <= 0.0 || rawUf.isNaN() || rawUf.isInfinite()) {
            return StandardSnap(0.1, 0.0)
        }
        val decade = 10.0.pow(kotlin.math.floor(log10(rawUf)))
        var best = E6_CAPS.first() * decade
        var minErr = abs(best - rawUf)
        for (m in E6_CAPS) {
            val candidate = m * decade
            val err = abs(candidate - rawUf)
            if (err < minErr) {
                minErr = err
                best = candidate
            }
        }
        val nextDecade = 10.0 * decade
        if (abs(nextDecade - rawUf) < minErr) best = nextDecade
        return StandardSnap(best, ((best - rawUf) / rawUf) * 100.0)
    }

    fun pickCapVoltageRating(workingVolts: Double): Int {
        val target = workingVolts * 1.45
        val ratings = intArrayOf(10, 16, 25, 35, 50, 63, 100, 160, 250)
        return ratings.firstOrNull { it >= target } ?: 250
    }

    fun pickResistorWattage(watts: Double): String = when {
        watts < 0.12 -> "¼W 1% MF"
        watts < 0.30 -> "½W 1% MF"
        watts < 0.70 -> "1W Metal Oxide"
        watts < 1.50 -> "2W Metal Oxide"
        watts < 3.50 -> "5W Wirewound"
        else -> "10W Ceramic"
    }

    fun formatOhms(ohms: Double): String = when {
        ohms >= 1_000_000.0 -> "${trim(ohms / 1_000_000.0)} MΩ"
        ohms >= 1_000.0 -> "${trim(ohms / 1_000.0)} kΩ"
        ohms >= 1.0 -> "${trim(ohms)} Ω"
        else -> "${trim(ohms, 2)} Ω"
    }

    fun formatCapUf(uf: Double): String = when {
        uf >= 1000.0 -> "${trim(uf / 1000.0, 2)} mF"
        uf >= 1.0 -> "${trim(uf, 1)} µF"
        uf >= 0.001 -> "${trim(uf * 1000.0, 0)} nF"
        else -> "${trim(uf * 1_000_000.0, 0)} pF"
    }

    fun formatFreq(hz: Double): String = when {
        hz >= 1000.0 -> "${trim(hz / 1000.0, if (hz >= 10000.0) 1 else 2)} kHz"
        else -> "${trim(hz, if (hz >= 100.0) 0 else 1)} Hz"
    }

    private fun trim(v: Double, decimals: Int = 2): String {
        val factor = 10.0.pow(decimals)
        val rounded = (v * factor).roundToInt() / factor
        return if (rounded == rounded.toLong().toDouble()) {
            rounded.toLong().toString()
        } else {
            val s = String.format(java.util.Locale.US, "%.${decimals}f", rounded)
            s.trimEnd('0').trimEnd('.')
        }
    }

    fun analyze(
        params: CircuitParameters,
        activeTransistor: TransistorSpec? = null
    ): CircuitAnalysisResult {
        val vcc = params.supplyVoltage
        val rl = params.loadOhms.coerceAtLeast(2.0)
        val avLinear = 10.0.pow(params.targetGainDb / 20.0)
        val vinRmsV = params.inputMvRms / 1000.0
        val voutTargetRmsV = vinRmsV * avLinear
        val voutTargetPeakV = voutTargetRmsV * sqrt(2.0)

        // Dropout headroom & peak swing depend on topology
        val (dropoutV, railSpanForSwing) = when (params.topology) {
            CircuitTopology.CLASS_A_CE -> 1.4 to (vcc / 2.0)
            CircuitTopology.CLASS_AB_PUSH_PULL -> 3.2 to vcc
            CircuitTopology.JLH_CLASS_A -> 2.8 to (vcc / 2.0)
            CircuitTopology.OPAMP_GAIN -> 1.8 to vcc
            CircuitTopology.DIFF_PAIR -> 2.5 to vcc
        }
        val maxVpk = (railSpanForSwing - dropoutV).coerceAtLeast(0.2)
        val maxUnclippedVpp = maxVpk * 2.0
        val maxUnclippedWatts = (maxVpk * maxVpk) / (2.0 * rl)

        val isClipping = voutTargetPeakV > maxVpk
        val effectiveVpk = voutTargetPeakV.coerceAtMost(maxVpk)
        val outputVpp = effectiveVpk * 2.0
        val outputRmsWatts = (effectiveVpk * effectiveVpk) / (2.0 * rl)
        val headroomPct = ((maxVpk - voutTargetPeakV) / maxVpk * 100.0).coerceIn(-100.0, 100.0)

        // Estimate input impedance, output impedance, bias point, thermal dissipation
        val iqA = params.quiescentMa / 1000.0
        val recommendations = mutableListOf<RecommendedComponent>()
        val nodes = mutableListOf<SchematicNode>()
        val alerts = mutableListOf<SafetyAlert>()

        val rin: Double
        val rout: Double
        val biasVb: Double
        val biasVe: Double
        val biasVc: Double
        val dissipationW: Double
        val efficiencyPct: Double
        val reqVceo: Double
        val reqIcA: Double
        val fLowPrimaryHz: Double
        val fLowSecondaryHz: Double
        val fHighHz: Double

        when (params.topology) {
            CircuitTopology.CLASS_A_CE -> {
                val ic = iqA.coerceIn(0.0005, 0.2)
                biasVc = (vcc * 0.55).coerceAtLeast(1.5)
                biasVe = (vcc * 0.12).coerceAtLeast(0.5)
                biasVb = biasVe + 0.65
                val rcExact = (vcc - biasVc) / ic
                val reExact = biasVe / ic
                val reAc = (rcExact / avLinear).coerceIn(22.0, reExact)
                val beta = activeTransistor?.hfeMin?.toDouble()?.coerceAtLeast(60.0) ?: 180.0
                val iDiv = ic / 8.0
                val r2Exact = biasVb / iDiv
                val r1Exact = (vcc - biasVb) / (iDiv + ic / beta)
                val rBaseEff = (r1Exact * r2Exact) / (r1Exact + r2Exact)
                val zBaseIn = beta * (0.026 / ic + reAc)
                rin = (rBaseEff * zBaseIn) / (rBaseEff + zBaseIn)
                rout = rcExact

                val rcSnap = snapToE24(rcExact)
                val reSnap = snapToE24(reExact)
                val r1Snap = snapToE24(r1Exact)
                val r2Snap = snapToE24(r2Exact)
                val cinTargetUf = snapCapUf(1e6 / (2.0 * PI * rin * 20.0))
                val coutTargetUf = snapCapUf(1e6 / (2.0 * PI * rl * 20.0))

                recommendations += RecommendedComponent(
                    "R1", "Upper Bias Divider", PartCategory.RESISTOR,
                    formatOhms(r1Exact), "${formatOhms(r1Snap.value)} (E24)",
                    pickResistorWattage((vcc - biasVb).pow(2) / r1Snap.value), r1Snap.errorPercent
                )
                recommendations += RecommendedComponent(
                    "R2", "Lower Bias Divider", PartCategory.RESISTOR,
                    formatOhms(r2Exact), "${formatOhms(r2Snap.value)} (E24)",
                    pickResistorWattage(biasVb.pow(2) / r2Snap.value), r2Snap.errorPercent
                )
                recommendations += RecommendedComponent(
                    "Rc", "Collector Load", PartCategory.RESISTOR,
                    formatOhms(rcExact), "${formatOhms(rcSnap.value)} (E24)",
                    pickResistorWattage((vcc - biasVc).pow(2) / rcSnap.value), rcSnap.errorPercent
                )
                recommendations += RecommendedComponent(
                    "Re", "Emitter Degeneration", PartCategory.RESISTOR,
                    formatOhms(reExact), "${formatOhms(reSnap.value)} (E24)",
                    pickResistorWattage(biasVe.pow(2) / reSnap.value), reSnap.errorPercent
                )
                recommendations += RecommendedComponent(
                    "Cin", "Input Coupling (20 Hz)", PartCategory.CAPACITOR,
                    formatCapUf(1e6 / (2.0 * PI * rin * 20.0)), "${formatCapUf(cinTargetUf.value)} Film/Elec",
                    "${pickCapVoltageRating(vcc)}V", cinTargetUf.errorPercent,
                    canApplyToSlider = true, suggestedValue = cinTargetUf.value
                )
                recommendations += RecommendedComponent(
                    "Cout", "Output Coupling (20 Hz)", PartCategory.CAPACITOR,
                    formatCapUf(1e6 / (2.0 * PI * rl * 20.0)), "${formatCapUf(coutTargetUf.value)} Elec",
                    "${pickCapVoltageRating(biasVc)}V", coutTargetUf.errorPercent,
                    canApplyToSlider = true, suggestedValue = coutTargetUf.value
                )

                val pDc = vcc * ic
                dissipationW = (pDc - outputRmsWatts).coerceAtLeast(pDc * 0.65)
                efficiencyPct = if (pDc > 0) (outputRmsWatts / pDc * 100.0).coerceIn(0.0, 25.0) else 0.0
                reqVceo = vcc * 1.25
                reqIcA = ic * 2.0

                fLowPrimaryHz = 1.0 / (2.0 * PI * rin * (params.inputCapUf * 1e-6))
                fLowSecondaryHz = 1.0 / (2.0 * PI * rl * (params.outputCapUf * 1e-6))
                val cMiller = (params.compCapPf * 1e-12) * (avLinear + 1.0)
                fHighHz = (1.0 / (2.0 * PI * (rout * 0.5).coerceAtLeast(100.0) * cMiller.coerceAtLeast(10e-12)))
                    .coerceIn(5_000.0, 450_000.0)

                nodes += SchematicNode("vcc", "+Vcc", "${trim(vcc, 1)}V")
                nodes += SchematicNode("vb", "Vb", "${trim(biasVb, 2)}V")
                nodes += SchematicNode("ve", "Ve", "${trim(biasVe, 2)}V")
                nodes += SchematicNode("vc", "Vc", "${trim(biasVc, 2)}V", isWarning = isClipping)
            }

            CircuitTopology.CLASS_AB_PUSH_PULL -> {
                rin = 22_000.0
                rout = 0.08
                biasVb = 0.65
                biasVe = 0.0
                biasVc = vcc
                val rfExact = 22_000.0
                val rgExact = rfExact / (avLinear - 1.0).coerceAtLeast(0.5)
                val reOutExact = 0.22
                val rfSnap = snapToE24(rfExact)
                val rgSnap = snapToE24(rgExact)
                val cinTargetUf = snapCapUf(1e6 / (2.0 * PI * rin * 12.0))
                val cfbTargetUf = snapCapUf(1e6 / (2.0 * PI * rgExact * 10.0))
                val zobelR = snapToE24(rl * 1.25)

                val iPeak = effectiveVpk / rl
                val pTotalRail = (2.0 * vcc * iPeak / PI) + (2.0 * vcc * iqA)
                dissipationW = (pTotalRail - outputRmsWatts).coerceAtLeast(2.0 * vcc * iqA)
                efficiencyPct = if (pTotalRail > 0) (outputRmsWatts / pTotalRail * 100.0).coerceIn(0.0, 78.5) else 0.0
                reqVceo = vcc * 2.0 * 1.25 // Sees nearly 2*Vcc on full swing
                reqIcA = (iPeak * 1.3).coerceAtLeast(0.5)

                recommendations += RecommendedComponent(
                    "Rf", "Feedback Resistor", PartCategory.RESISTOR,
                    formatOhms(rfExact), "${formatOhms(rfSnap.value)} (E24)",
                    "½W 1% MF", rfSnap.errorPercent
                )
                recommendations += RecommendedComponent(
                    "Rg", "Gain-Set Resistor", PartCategory.RESISTOR,
                    formatOhms(rgExact), "${formatOhms(rgSnap.value)} (E24)",
                    "½W 1% MF", rgSnap.errorPercent
                )
                recommendations += RecommendedComponent(
                    "Re1/2", "Emitter Ballast (×2)", PartCategory.RESISTOR,
                    "0.22 Ω", "0.22 Ω (5%)",
                    pickResistorWattage(iPeak * iPeak * 0.5 * reOutExact), 0.0
                )
                recommendations += RecommendedComponent(
                    "Rz", "Output Zobel Resistor", PartCategory.RESISTOR,
                    formatOhms(rl * 1.25), "${formatOhms(zobelR.value)} (E24)",
                    "2W Metal Oxide", zobelR.errorPercent
                )
                recommendations += RecommendedComponent(
                    "Cin", "Input Coupling (12 Hz)", PartCategory.CAPACITOR,
                    formatCapUf(1e6 / (2.0 * PI * rin * 12.0)), "${formatCapUf(cinTargetUf.value)} Poly Film",
                    "${pickCapVoltageRating(vcc)}V", cinTargetUf.errorPercent,
                    canApplyToSlider = true, suggestedValue = cinTargetUf.value
                )
                recommendations += RecommendedComponent(
                    "Cfb", "Feedback Ground Cap", PartCategory.CAPACITOR,
                    formatCapUf(1e6 / (2.0 * PI * rgExact * 10.0)), "${formatCapUf(cfbTargetUf.value)} Bipolar",
                    "${pickCapVoltageRating(16.0)}V", cfbTargetUf.errorPercent,
                    canApplyToSlider = true, suggestedValue = cfbTargetUf.value
                )

                fLowPrimaryHz = 1.0 / (2.0 * PI * rin * (params.inputCapUf * 1e-6))
                fLowSecondaryHz = 1.0 / (2.0 * PI * rgExact * (params.outputCapUf * 1e-6))
                // VAS Miller pole dominates HF roll-off: fH = gm_vas / (2*pi*Cdom*Av)
                val gmVas = 0.015 // typical 6-8 mA VAS transconductance approx
                fHighHz = (1.0 / (2.0 * PI * 18_000.0 * (params.compCapPf * 1e-12) * 0.25))
                    .coerceIn(12_000.0, 260_000.0)

                nodes += SchematicNode("vpos", "+Vcc", "+${trim(vcc, 1)}V")
                nodes += SchematicNode("vneg", "-Vee", "-${trim(vcc, 1)}V")
                nodes += SchematicNode("out", "Vout DC", "0.02V", isWarning = isClipping)
                nodes += SchematicNode("iq", "Iq Bias", "${trim(params.quiescentMa, 0)}mA", isWarning = params.quiescentMa > 150)
            }

            CircuitTopology.JLH_CLASS_A -> {
                val iq = iqA.coerceIn(0.2, 3.0)
                rin = 18_000.0
                rout = 0.25
                biasVc = vcc / 2.0
                biasVb = biasVc + 0.7
                biasVe = biasVc - 0.7
                val rfExact = 2700.0
                val rgExact = (rfExact / (avLinear - 1.0).coerceAtLeast(0.5)).coerceAtLeast(68.0)
                val rfSnap = snapToE24(rfExact)
                val rgSnap = snapToE24(rgExact)
                val coutRec = snapCapUf(1e6 / (2.0 * PI * rl * 18.0))
                val cinRec = snapCapUf(1e6 / (2.0 * PI * rin * 15.0))

                val pDc = vcc * iq
                dissipationW = (pDc - outputRmsWatts).coerceAtLeast(pDc * 0.75)
                efficiencyPct = if (pDc > 0) (outputRmsWatts / pDc * 100.0).coerceIn(0.0, 25.0) else 0.0
                reqVceo = vcc * 1.35
                reqIcA = iq * 1.5

                recommendations += RecommendedComponent(
                    "Rf", "Feedback Resistor", PartCategory.RESISTOR,
                    formatOhms(rfExact), "${formatOhms(rfSnap.value)} (E24)",
                    "½W 1% MF", rfSnap.errorPercent
                )
                recommendations += RecommendedComponent(
                    "Rfb", "Shunt Gain Resistor", PartCategory.RESISTOR,
                    formatOhms(rgExact), "${formatOhms(rgSnap.value)} (E24)",
                    "½W 1% MF", rgSnap.errorPercent
                )
                recommendations += RecommendedComponent(
                    "Cboot", "Bootstrap Cap", PartCategory.CAPACITOR,
                    "100 µF", "100 µF Elec",
                    "${pickCapVoltageRating(vcc)}V", 0.0
                )
                recommendations += RecommendedComponent(
                    "Cin", "Input Coupling (15 Hz)", PartCategory.CAPACITOR,
                    formatCapUf(1e6 / (2.0 * PI * rin * 15.0)), "${formatCapUf(cinRec.value)} Film",
                    "${pickCapVoltageRating(vcc)}V", cinRec.errorPercent,
                    canApplyToSlider = true, suggestedValue = cinRec.value
                )
                recommendations += RecommendedComponent(
                    "Cout", "Speaker Cap (18 Hz)", PartCategory.CAPACITOR,
                    formatCapUf(1e6 / (2.0 * PI * rl * 18.0)), "${formatCapUf(coutRec.value)} Low-ESR",
                    "${pickCapVoltageRating(biasVc)}V", coutRec.errorPercent,
                    canApplyToSlider = true, suggestedValue = coutRec.value
                )

                fLowPrimaryHz = 1.0 / (2.0 * PI * rin * (params.inputCapUf * 1e-6))
                fLowSecondaryHz = 1.0 / (2.0 * PI * rl * (params.outputCapUf * 1e-6))
                fHighHz = (1.0 / (2.0 * PI * 22_000.0 * (params.compCapPf * 1e-12) * 0.18))
                    .coerceIn(15_000.0, 280_000.0)

                nodes += SchematicNode("vcc", "+Vcc", "${trim(vcc, 1)}V")
                nodes += SchematicNode("mid", "Mid-Rail", "${trim(biasVc, 1)}V", isWarning = isClipping)
                nodes += SchematicNode("iq", "Class-A Iq", "${trim(iq, 2)}A", isWarning = dissipationW > 45.0)
                nodes += SchematicNode("pd", "Heat/Ch", "${trim(dissipationW, 1)}W", isWarning = dissipationW > 35.0)
            }

            CircuitTopology.OPAMP_GAIN -> {
                rin = 47_000.0
                rout = 10.0
                biasVb = 0.0
                biasVe = 0.0
                biasVc = vcc
                val rgExact = 1000.0
                val rfExact = rgExact * (avLinear - 1.0).coerceAtLeast(0.1)
                val rgSnap = snapToE24(rgExact)
                val rfSnap = snapToE24(rfExact)
                val cinRec = snapCapUf(1e6 / (2.0 * PI * rin * 10.0))
                val coutRec = snapCapUf(1e6 / (2.0 * PI * rl * 20.0))

                val pStatic = 2.0 * vcc * iqA
                dissipationW = pStatic + (outputRmsWatts * 0.45)
                efficiencyPct = if ((pStatic + outputRmsWatts) > 0)
                    (outputRmsWatts / (pStatic + outputRmsWatts) * 100.0).coerceIn(0.0, 65.0) else 0.0
                reqVceo = vcc * 2.0 // OpAmp rated by total rail-to-rail span
                reqIcA = (effectiveVpk / rl).coerceAtLeast(0.01)

                recommendations += RecommendedComponent(
                    "R1", "Input Pull-Down", PartCategory.RESISTOR,
                    "47 kΩ", "47 kΩ (E24)", "¼W 1% MF", 0.0
                )
                recommendations += RecommendedComponent(
                    "Rf", "Feedback Resistor", PartCategory.RESISTOR,
                    formatOhms(rfExact), "${formatOhms(rfSnap.value)} (E24)",
                    "¼W 1% MF", rfSnap.errorPercent
                )
                recommendations += RecommendedComponent(
                    "Rg", "Ground Gain Resistor", PartCategory.RESISTOR,
                    formatOhms(rgExact), "${formatOhms(rgSnap.value)} (E24)",
                    "¼W 1% MF", rgSnap.errorPercent
                )
                recommendations += RecommendedComponent(
                    "Cin", "Input Coupling (10 Hz)", PartCategory.CAPACITOR,
                    formatCapUf(1e6 / (2.0 * PI * rin * 10.0)), "${formatCapUf(cinRec.value)} Poly Film",
                    "${pickCapVoltageRating(vcc)}V", cinRec.errorPercent,
                    canApplyToSlider = true, suggestedValue = cinRec.value
                )
                recommendations += RecommendedComponent(
                    "Cbp", "Output/Decouple Cap", PartCategory.CAPACITOR,
                    formatCapUf(1e6 / (2.0 * PI * rl * 20.0)), "${formatCapUf(coutRec.value)} Elec",
                    "${pickCapVoltageRating(vcc)}V", coutRec.errorPercent,
                    canApplyToSlider = true, suggestedValue = coutRec.value
                )

                val gbwHz = (activeTransistor?.ftMhz ?: 10.0) * 1_000_000.0
                val opampPole = (gbwHz / avLinear).coerceAtLeast(10_000.0)
                val capPole = 1.0 / (2.0 * PI * rfExact * (params.compCapPf * 1e-12))
                fHighHz = minOf(opampPole, capPole).coerceIn(8_000.0, 500_000.0)
                fLowPrimaryHz = 1.0 / (2.0 * PI * rin * (params.inputCapUf * 1e-6))
                fLowSecondaryHz = 1.0 / (2.0 * PI * rl * (params.outputCapUf * 1e-6))

                nodes += SchematicNode("vpos", "+V", "+${trim(vcc, 1)}V")
                nodes += SchematicNode("vneg", "-V", "-${trim(vcc, 1)}V")
                nodes += SchematicNode("gain", "Av", "${trim(avLinear, 1)}×")
                nodes += SchematicNode("vout", "Vpp", "${trim(outputVpp, 1)}V", isWarning = isClipping)
            }

            CircuitTopology.DIFF_PAIR -> {
                val iTail = iqA.coerceIn(0.0005, 0.02)
                val iSide = iTail / 2.0
                val rcExact = (vcc * 0.35) / iSide
                val rTailExact = (vcc - 0.7) / iTail
                val re = 0.026 / iSide
                val rcSnap = snapToE24(rcExact)
                val rTailSnap = snapToE24(rTailExact)
                rin = 47_000.0
                rout = rcExact
                biasVb = 0.0
                biasVe = 0.65
                biasVc = -(vcc - (iSide * rcExact))
                val cinRec = snapCapUf(1e6 / (2.0 * PI * rin * 12.0))

                dissipationW = (2.0 * vcc * iTail).coerceAtLeast(0.02)
                efficiencyPct = 10.0
                reqVceo = vcc * 2.0 * 1.15
                reqIcA = iTail * 1.5

                recommendations += RecommendedComponent(
                    "Rc1/2", "Matched Collector Load", PartCategory.RESISTOR,
                    formatOhms(rcExact), "${formatOhms(rcSnap.value)} (1% matched)",
                    pickResistorWattage(iSide * iSide * rcSnap.value), rcSnap.errorPercent
                )
                recommendations += RecommendedComponent(
                    "Rtail", "Tail Bias Resistor", PartCategory.RESISTOR,
                    formatOhms(rTailExact), "${formatOhms(rTailSnap.value)} (E24)",
                    pickResistorWattage(iTail * iTail * rTailSnap.value), rTailSnap.errorPercent
                )
                recommendations += RecommendedComponent(
                    "Re1/2", "Degeneration (×2)", PartCategory.RESISTOR,
                    formatOhms((rcExact / (2.0 * avLinear) - re).coerceAtLeast(22.0)),
                    "${formatOhms(snapToE24((rcExact / (2.0 * avLinear) - re).coerceAtLeast(22.0)).value)} (E24)",
                    "¼W 1% MF", 0.0
                )
                recommendations += RecommendedComponent(
                    "Cin", "Input Coupling (12 Hz)", PartCategory.CAPACITOR,
                    formatCapUf(1e6 / (2.0 * PI * rin * 12.0)), "${formatCapUf(cinRec.value)} Film",
                    "${pickCapVoltageRating(vcc)}V", cinRec.errorPercent,
                    canApplyToSlider = true, suggestedValue = cinRec.value
                )

                fLowPrimaryHz = 1.0 / (2.0 * PI * rin * (params.inputCapUf * 1e-6))
                fLowSecondaryHz = 1.0 / (2.0 * PI * rl * (params.outputCapUf * 1e-6))
                fHighHz = (1.0 / (2.0 * PI * (rcExact * 0.4).coerceAtLeast(200.0) * (params.compCapPf * 1e-12)))
                    .coerceIn(10_000.0, 400_000.0)

                nodes += SchematicNode("vpos", "+Vcc", "+${trim(vcc, 1)}V")
                nodes += SchematicNode("vneg", "-Vee", "-${trim(vcc, 1)}V")
                nodes += SchematicNode("itail", "I-Tail", "${trim(params.quiescentMa, 1)}mA")
                nodes += SchematicNode("vc", "Vc", "${trim(biasVc, 1)}V", isWarning = isClipping)
            }
        }

        // Generate 96 logarithmically spaced points from 10 Hz to 100 kHz
        val fMin = 10.0
        val fMax = 100_000.0
        val points = (0..95).map { idx ->
            val t = idx / 95.0
            val f = fMin * (fMax / fMin).pow(t)
            val hp1 = (f / fLowPrimaryHz) / sqrt(1.0 + (f / fLowPrimaryHz).pow(2))
            val hp2 = (f / fLowSecondaryHz) / sqrt(1.0 + (f / fLowSecondaryHz).pow(2))
            val lp1 = 1.0 / sqrt(1.0 + (f / fHighHz).pow(2))
            val mag = avLinear * hp1 * hp2 * lp1
            val gainDb = (20.0 * log10(mag.coerceAtLeast(1e-6))).coerceIn(-40.0, 60.0)
            val phaseRad = atan(fLowPrimaryHz / f) + atan(fLowSecondaryHz / f) - atan(f / fHighHz)
            FrequencyPoint(f, gainDb, Math.toDegrees(phaseRad))
        }

        // Find real combined -3dB points numerically from transfer function
        val midDb = params.targetGainDb
        val fL = points.firstOrNull { it.gainDb >= midDb - 3.0 }?.frequencyHz ?: fLowPrimaryHz
        val fH = points.lastOrNull { it.gainDb >= midDb - 3.0 }?.frequencyHz ?: fHighHz

        // Safety alerts
        if (isClipping) {
            alerts += SafetyAlert(
                "Output Clipping Detected",
                "Target swing (${trim(voutTargetPeakV * 2, 1)} Vpp) exceeds rail headroom (${trim(maxUnclippedVpp, 1)} Vpp). Raise supply voltage or lower gain/input.",
                AlertSeverity.CRITICAL
            )
        }
        if (activeTransistor != null) {
            when (checkCompatibility(activeTransistor, reqVceo, reqIcA, dissipationW)) {
                RailCompatibility.EXCEEDS_VOLTAGE -> alerts += SafetyAlert(
                    "${activeTransistor.partNumber} Voltage Exceeded",
                    "Circuit requires ~${trim(reqVceo, 0)}V Vceo; ${activeTransistor.partNumber} is rated ${trim(activeTransistor.vceoVolts, 0)}V. Check Parts tab for substitutes.",
                    AlertSeverity.CRITICAL
                )
                RailCompatibility.EXCEEDS_CURRENT -> alerts += SafetyAlert(
                    "${activeTransistor.partNumber} Current Exceeded",
                    "Peak load current (${trim(reqIcA, 2)}A) exceeds ${activeTransistor.partNumber} Ic max (${trim(activeTransistor.icMaxAmps, 2)}A).",
                    AlertSeverity.CRITICAL
                )
                RailCompatibility.EXCEEDS_POWER -> alerts += SafetyAlert(
                    "${activeTransistor.partNumber} Thermal Overload",
                    "Estimated dissipation (${trim(dissipationW, 1)}W) exceeds package Pd (${trim(activeTransistor.pdWatts, 1)}W).",
                    AlertSeverity.CRITICAL
                )
                RailCompatibility.MARGINAL -> alerts += SafetyAlert(
                    "Tight Safety Margin",
                    "${activeTransistor.partNumber} is operating above 75% of its max voltage or dissipation rating.",
                    AlertSeverity.WARNING
                )
                RailCompatibility.SAFE -> Unit
            }
        }
        if (fL > 35.0) {
            alerts += SafetyAlert(
                "Bass Roll-off Above 35 Hz",
                "-3 dB low cutoff is ${formatFreq(fL)}. Increase Cin/Cout or tap Apply E24 Values for flat 20 Hz bass.",
                AlertSeverity.WARNING
            )
        }
        if (fH < 20_000.0) {
            alerts += SafetyAlert(
                "Treble Roll-off Below 20 kHz",
                "-3 dB high cutoff is ${formatFreq(fH)}. Reduce Cdom compensation capacitor to restore airy highs.",
                AlertSeverity.WARNING
            )
        }
        if (dissipationW > 18.0 && params.topology != CircuitTopology.CLASS_A_CE) {
            alerts += SafetyAlert(
                "Heatsink Required",
                "Est. ${trim(dissipationW, 1)}W thermal dissipation per channel. Use the Heat Calc tool to size your heatsink.",
                AlertSeverity.WARNING
            )
        }

        return CircuitAnalysisResult(
            midbandGainDb = params.targetGainDb,
            voltageGainLinear = avLinear,
            lowCutoffHz = fL,
            highCutoffHz = fH,
            outputRmsWatts = outputRmsWatts,
            maxUnclippedWatts = maxUnclippedWatts,
            outputVpp = outputVpp,
            maxUnclippedVpp = maxUnclippedVpp,
            isClipping = isClipping,
            clippingHeadroomPercent = headroomPct,
            dissipationWatts = dissipationW,
            efficiencyPercent = efficiencyPct,
            requiredVceo = reqVceo,
            requiredIcAmps = reqIcA,
            inputImpedanceOhms = rin,
            outputImpedanceOhms = rout,
            biasVbVolts = biasVb,
            biasVeVolts = biasVe,
            biasVcVolts = biasVc,
            frequencyCurve = points,
            recommendations = recommendations,
            schematicNodes = nodes,
            alerts = alerts
        )
    }

    fun checkCompatibility(
        part: TransistorSpec,
        reqVceo: Double,
        reqIcA: Double,
        reqPdW: Double
    ): RailCompatibility {
        if (reqVceo > part.vceoVolts) return RailCompatibility.EXCEEDS_VOLTAGE
        if (reqIcA > part.icMaxAmps) return RailCompatibility.EXCEEDS_CURRENT
        if (reqPdW > part.pdWatts * 0.85) return RailCompatibility.EXCEEDS_POWER
        val vRatio = reqVceo / part.vceoVolts
        val pRatio = reqPdW / part.pdWatts
        if (vRatio > 0.78 || pRatio > 0.65) return RailCompatibility.MARGINAL
        return RailCompatibility.SAFE
    }

    fun findSubstitutions(
        target: TransistorSpec,
        catalog: List<TransistorSpec>
    ): List<SubstitutionCandidate> {
        return catalog
            .filter { it.partNumber != target.partNumber && it.polarity == target.polarity }
            .mapNotNull { cand ->
                val vRatio = cand.vceoVolts / target.vceoVolts.coerceAtLeast(1.0)
                val iRatio = cand.icMaxAmps / target.icMaxAmps.coerceAtLeast(0.01)
                val pRatio = cand.pdWatts / target.pdWatts.coerceAtLeast(0.1)

                // Reject wildly under-rated substitutes
                if (vRatio < 0.75 || iRatio < 0.45 || pRatio < 0.55) return@mapNotNull null

                var score = 50
                val badges = mutableListOf<String>()

                if (cand.role == target.role) score += 16
                if (cand.packageType == target.packageType) {
                    score += 12
                    badges += "Same Package"
                }
                val dropIn = cand.pinout == target.pinout && cand.packageType == target.packageType
                if (dropIn) {
                    score += 14
                    badges += "Drop-in Pinout"
                } else if (cand.pinout != target.pinout) {
                    badges += "Check Pinout"
                }
                if (cand.vceoVolts >= target.vceoVolts) {
                    score += 6
                    if (cand.vceoVolts > target.vceoVolts * 1.15) badges += "Higher Vceo"
                }
                if (cand.icMaxAmps >= target.icMaxAmps) score += 4
                if (cand.ftMhz > target.ftMhz * 1.15) badges += "Higher fT"
                if (target.aliases.contains(cand.partNumber, ignoreCase = true) ||
                    cand.aliases.contains(target.partNumber, ignoreCase = true)
                ) {
                    score += 10
                    badges += "Known Sub"
                }

                SubstitutionCandidate(
                    candidate = cand,
                    score = score.coerceIn(0, 99),
                    isDropInPinout = dropIn,
                    badges = badges.distinct().take(3),
                    deltaVceo = cand.vceoVolts - target.vceoVolts,
                    deltaIc = cand.icMaxAmps - target.icMaxAmps,
                    deltaPd = cand.pdWatts - target.pdWatts,
                    deltaFt = cand.ftMhz - target.ftMhz
                )
            }
            .sortedByDescending { it.score }
            .take(6)
    }
}
