package com.example.domain

import kotlin.math.PI
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

object CalculatorEngine {

    data class BiasResult(
        val r1Exact: Double,
        val r2Exact: Double,
        val rcExact: Double,
        val reExact: Double,
        val r1E24: Double,
        val r2E24: Double,
        val rcE24: Double,
        val reE24: Double,
        val vBase: Double,
        val vEmitter: Double,
        val vCollector: Double,
        val vce: Double,
        val pdTransistorMw: Double
    )

    fun calcBjtBias(vcc: Double, icMa: Double, hfe: Double, emitterFraction: Double = 0.12): BiasResult {
        val ic = (icMa / 1000.0).coerceAtLeast(0.0001)
        val ve = (vcc * emitterFraction).coerceAtLeast(0.4)
        val vc = ve + (vcc - ve) * 0.5
        val vb = ve + 0.65
        val rc = (vcc - vc) / ic
        val re = ve / ic
        val iDiv = ic / 8.0
        val r2 = vb / iDiv
        val r1 = (vcc - vb) / (iDiv + ic / hfe.coerceAtLeast(20.0))
        val vce = vc - ve
        return BiasResult(
            r1Exact = r1,
            r2Exact = r2,
            rcExact = rc,
            reExact = re,
            r1E24 = CircuitEngine.snapToE24(r1).value,
            r2E24 = CircuitEngine.snapToE24(r2).value,
            rcE24 = CircuitEngine.snapToE24(rc).value,
            reE24 = CircuitEngine.snapToE24(re).value,
            vBase = vb,
            vEmitter = ve,
            vCollector = vc,
            vce = vce,
            pdTransistorMw = vce * ic * 1000.0
        )
    }

    data class RcCapResult(
        val capUfExact: Double,
        val capUfStandard: Double,
        val actualCutoffHz: Double,
        val reactanceAt1kHz: Double
    )

    fun calcCouplingCap(resistanceOhms: Double, targetCutoffHz: Double): RcCapResult {
        val r = resistanceOhms.coerceAtLeast(1.0)
        val f = targetCutoffHz.coerceAtLeast(1.0)
        val cFarads = 1.0 / (2.0 * PI * r * f)
        val cUf = cFarads * 1e6
        val stdUf = CircuitEngine.snapCapUf(cUf).value
        val actualF = 1.0 / (2.0 * PI * r * (stdUf * 1e-6))
        val xc1k = 1.0 / (2.0 * PI * 1000.0 * (stdUf * 1e-6))
        return RcCapResult(cUf, stdUf, actualF, xc1k)
    }

    data class PowerResult(
        val vrms: Double,
        val vpeak: Double,
        val vpp: Double,
        val irms: Double,
        val recommendedRailV: Double,
        val gainDbFrom1V: Double
    )

    fun calcPowerFromWatts(watts: Double, loadOhms: Double): PowerResult {
        val w = watts.coerceAtLeast(0.01)
        val rl = loadOhms.coerceAtLeast(1.0)
        val vrms = sqrt(w * rl)
        val vpk = vrms * sqrt(2.0)
        val vpp = vpk * 2.0
        val irms = vrms / rl
        val rail = vpk + 4.0 // Typical BJT drop + sag margin
        val dbv = 20.0 * log10(vrms)
        return PowerResult(vrms, vpk, vpp, irms, rail, dbv)
    }

    data class ThermalResult(
        val requiredTotalRth: Double,
        val requiredHeatsinkRth: Double,
        val maxPowerNoSinkW: Double,
        val marginPercent: Double,
        val statusLabel: String
    )

    fun calcHeatsink(
        dissipationW: Double,
        tjMaxC: Double,
        ambientC: Double,
        rthJc: Double,
        rthCs: Double
    ): ThermalResult {
        val pd = dissipationW.coerceAtLeast(0.1)
        val deltaT = (tjMaxC - ambientC).coerceAtLeast(5.0)
        val totalRth = deltaT / pd
        val hsRth = totalRth - rthJc - rthCs
        val maxNoSink = deltaT / 35.0 // approx TO-220/TO-3P bare ambient ~35-50 C/W
        val status = when {
            hsRth <= 0.0 -> "Impossible — Parallel devices"
            hsRth < 0.8 -> "Fan-cooled / Massive Fin Sink"
            hsRth < 2.2 -> "Large Extruded Heatsink"
            hsRth < 6.0 -> "Medium Finned Heatsink"
            else -> "Small Clip-on Heatsink OK"
        }
        val margin = ((hsRth / 10.0) * 100.0).coerceIn(0.0, 100.0)
        return ThermalResult(totalRth, hsRth, maxNoSink, margin, status)
    }

    data class ZobelResult(
        val rZobelExact: Double,
        val rZobelE24: Double,
        val cZobelNf: Double,
        val cornerFreqKhz: Double
    )

    fun calcZobel(loadOhms: Double, voiceCoilMh: Double): ZobelResult {
        val r = loadOhms.coerceAtLeast(2.0)
        val l = (voiceCoilMh / 1000.0).coerceAtLeast(0.00005)
        val rz = r * 1.25
        val cFarads = l / (r * r)
        val corner = 1.0 / (2.0 * PI * rz * cFarads)
        return ZobelResult(
            rZobelExact = rz,
            rZobelE24 = CircuitEngine.snapToE24(rz).value,
            cZobelNf = cFarads * 1e9,
            cornerFreqKhz = corner / 1000.0
        )
    }
}
