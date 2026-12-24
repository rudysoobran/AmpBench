package com.example

import com.example.data.local.CircuitPresets
import com.example.data.local.TransistorSeedData
import com.example.domain.CalculatorEngine
import com.example.domain.CircuitEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CircuitEngineTest {

    @Test
    fun snapToE24_roundsToNearestStandardValue() {
        val snap = CircuitEngine.snapToE24(4621.0)
        assertEquals(4700.0, snap.value, 1.0)
        assertTrue(snap.errorPercent > 1.0 && snap.errorPercent < 2.5)
    }

    @Test
    fun analyze_classAb_detectsClippingAtLowVoltageAndHighGain() {
        val preset = CircuitPresets.byId("class_ab_pp")
        val lowRail = preset.copy(supplyVoltage = 12.0, inputMvRms = 1000.0, targetGainDb = 30.0)
        val highRail = preset.copy(supplyVoltage = 45.0, inputMvRms = 775.0, targetGainDb = 26.0)

        val lowRes = CircuitEngine.analyze(lowRail)
        val highRes = CircuitEngine.analyze(highRail)

        assertTrue(lowRes.isClipping)
        assertFalse(highRes.isClipping)
        assertTrue(highRes.maxUnclippedWatts > lowRes.maxUnclippedWatts)
    }

    @Test
    fun analyze_generates96LogarithmicPointsAcrossAudioBand() {
        val res = CircuitEngine.analyze(CircuitPresets.byId("class_a_ce"))
        assertEquals(96, res.frequencyCurve.size)
        assertEquals(10.0, res.frequencyCurve.first().frequencyHz, 0.1)
        assertEquals(100_000.0, res.frequencyCurve.last().frequencyHz, 1.0)
        assertTrue(res.lowCutoffHz > 0.0 && res.highCutoffHz > res.lowCutoffHz)
    }

    @Test
    fun findSubstitutions_ranksCompatibleSamePolarityHigher() {
        val target = TransistorSeedData.all.first { it.partNumber == "2SC5200" }
        val subs = CircuitEngine.findSubstitutions(target, TransistorSeedData.all)
        assertTrue(subs.isNotEmpty())
        assertTrue(subs.all { it.candidate.polarity == target.polarity })
        assertTrue(subs.any { it.candidate.partNumber == "MJL21194" })
    }

    @Test
    fun calculatorEngine_heatsinkAndZobelReturnSensibleValues() {
        val thermal = CalculatorEngine.calcHeatsink(
            dissipationW = 20.0,
            tjMaxC = 150.0,
            ambientC = 30.0,
            rthJc = 1.0,
            rthCs = 0.5
        )
        assertEquals(6.0, thermal.requiredTotalRth, 0.01)
        assertEquals(4.5, thermal.requiredHeatsinkRth, 0.01)

        val zobel = CalculatorEngine.calcZobel(loadOhms = 8.0, voiceCoilMh = 0.8)
        assertEquals(10.0, zobel.rZobelE24, 0.1)
        assertTrue(zobel.cZobelNf > 10_000.0 && zobel.cZobelNf < 15_000.0)
    }
}
