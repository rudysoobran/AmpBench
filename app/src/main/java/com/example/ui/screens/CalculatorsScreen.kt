package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.CalculatorEngine
import com.example.domain.CircuitEngine
import com.example.ui.components.LabPanel
import com.example.ui.components.MetricTile
import com.example.ui.components.ParameterStepperSlider
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.CopperAmber
import com.example.ui.theme.LabOutline
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.OnPhosphorTeal
import com.example.ui.theme.PhaseBlue
import com.example.ui.theme.PhosphorTeal
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private enum class CalcTool(val label: String) {
    BIAS("Bias Q-Point"),
    CAPS("Coupling Caps"),
    POWER("Power & Rail"),
    THERMAL("Heatsink"),
    ZOBEL("Zobel Network")
}

@Composable
fun CalculatorsScreen(
    activeSupplyV: Double,
    activeLoadOhms: Double,
    activeDissipationW: Double,
    modifier: Modifier = Modifier
) {
    var selectedTool by remember { mutableStateOf(CalcTool.BIAS) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "BENCHTOP CALCULATORS",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CalcTool.entries.forEach { tool ->
                        val selected = selectedTool == tool
                        FilterChip(
                            selected = selected,
                            onClick = { selectedTool = tool },
                            label = { Text(tool.label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PhosphorTeal,
                                selectedLabelColor = OnPhosphorTeal,
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = LabOutline,
                                selectedBorderColor = PhosphorTeal
                            ),
                            modifier = Modifier.testTag("calc_tab_${tool.name.lowercase()}")
                        )
                    }
                }
            }
        }

        item {
            when (selectedTool) {
                CalcTool.BIAS -> BiasCalculatorCard(defaultVcc = activeSupplyV.coerceIn(5.0, 48.0))
                CalcTool.CAPS -> CouplingCapCalculatorCard(defaultLoad = activeLoadOhms.coerceIn(4.0, 47000.0))
                CalcTool.POWER -> PowerCalculatorCard(defaultLoad = activeLoadOhms.coerceIn(4.0, 32.0))
                CalcTool.THERMAL -> ThermalCalculatorCard(defaultPd = activeDissipationW.coerceIn(1.0, 120.0))
                CalcTool.ZOBEL -> ZobelCalculatorCard(defaultLoad = activeLoadOhms.coerceIn(4.0, 16.0))
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun BiasCalculatorCard(defaultVcc: Double) {
    var vcc by remember { mutableDoubleStateOf(defaultVcc) }
    var icMa by remember { mutableDoubleStateOf(4.0) }
    var hfe by remember { mutableDoubleStateOf(200.0) }

    val res = remember(vcc, icMa, hfe) { CalculatorEngine.calcBjtBias(vcc, icMa, hfe) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LabPanel {
            Text("BJT Voltage-Divider Bias", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Text(
                "Stiff divider (Idiv = Ic/8) with Ve ≈ 12% Vcc for thermal stability",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ParameterStepperSlider(
                    label = "Supply Vcc",
                    valueText = "${String.format(java.util.Locale.US, "%.1f", vcc)} V",
                    value = vcc.toFloat(),
                    range = 5f..60f,
                    step = 1f,
                    accent = CopperAmber,
                    testTagPrefix = "bias_vcc",
                    onValueChange = { vcc = it.toDouble() }
                )
                ParameterStepperSlider(
                    label = "Target Ic (Quiescent)",
                    valueText = "${String.format(java.util.Locale.US, "%.1f", icMa)} mA",
                    value = icMa.toFloat(),
                    range = 0.5f..50f,
                    step = 0.5f,
                    accent = PhosphorTeal,
                    testTagPrefix = "bias_ic",
                    onValueChange = { icMa = it.toDouble() }
                )
                ParameterStepperSlider(
                    label = "Transistor hFE (Beta)",
                    valueText = "${hfe.toInt()}",
                    value = hfe.toFloat(),
                    range = 40f..600f,
                    step = 20f,
                    accent = PhaseBlue,
                    testTagPrefix = "bias_hfe",
                    onValueChange = { hfe = it.toDouble() }
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile("R1 (E24)", CircuitEngine.formatOhms(res.r1E24), "Exact: ${CircuitEngine.formatOhms(res.r1Exact)}", CopperAmber, Modifier.weight(1f))
            MetricTile("R2 (E24)", CircuitEngine.formatOhms(res.r2E24), "Exact: ${CircuitEngine.formatOhms(res.r2Exact)}", CopperAmber, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile("Rc (E24)", CircuitEngine.formatOhms(res.rcE24), "Exact: ${CircuitEngine.formatOhms(res.rcExact)}", PhosphorTeal, Modifier.weight(1f))
            MetricTile("Re (E24)", CircuitEngine.formatOhms(res.reE24), "Exact: ${CircuitEngine.formatOhms(res.reExact)}", PhosphorTeal, Modifier.weight(1f))
        }
        LabPanel {
            Text("CALCULATED DC Q-POINT", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Vb: ${String.format(java.util.Locale.US, "%.2f", res.vBase)}V", style = MonoMetricMedium, color = TextPrimary)
                Text("Ve: ${String.format(java.util.Locale.US, "%.2f", res.vEmitter)}V", style = MonoMetricMedium, color = TextPrimary)
                Text("Vc: ${String.format(java.util.Locale.US, "%.2f", res.vCollector)}V", style = MonoMetricMedium, color = PhosphorTeal)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Vce = ${String.format(java.util.Locale.US, "%.2f", res.vce)}V  •  Transistor Pd = ${String.format(java.util.Locale.US, "%.0f", res.pdTransistorMw)} mW",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun CouplingCapCalculatorCard(defaultLoad: Double) {
    var resistance by remember { mutableDoubleStateOf(if (defaultLoad > 500) 10000.0 else defaultLoad) }
    var targetHz by remember { mutableDoubleStateOf(20.0) }
    val res = remember(resistance, targetHz) { CalculatorEngine.calcCouplingCap(resistance, targetHz) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LabPanel {
            Text("Coupling & Bypass Capacitor", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Text("Finds standard capacitor value for a target -3 dB low-frequency corner", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ParameterStepperSlider(
                    label = "Load / Input Impedance",
                    valueText = CircuitEngine.formatOhms(resistance),
                    value = resistance.toFloat(),
                    range = 4f..47000f,
                    step = if (resistance > 500) 500f else 2f,
                    accent = CopperAmber,
                    testTagPrefix = "cap_res",
                    onValueChange = { resistance = it.toDouble() }
                )
                ParameterStepperSlider(
                    label = "Target -3 dB Cutoff",
                    valueText = "${String.format(java.util.Locale.US, "%.1f", targetHz)} Hz",
                    value = targetHz.toFloat(),
                    range = 5f..250f,
                    step = 5f,
                    accent = PhaseBlue,
                    testTagPrefix = "cap_hz",
                    onValueChange = { targetHz = it.toDouble() }
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile("Standard Cap", CircuitEngine.formatCapUf(res.capUfStandard), "Exact: ${CircuitEngine.formatCapUf(res.capUfExact)}", PhaseBlue, Modifier.weight(1f))
            MetricTile("Actual fL (-3dB)", CircuitEngine.formatFreq(res.actualCutoffHz), "Xc @ 1kHz: ${CircuitEngine.formatOhms(res.reactanceAt1kHz)}", PhosphorTeal, Modifier.weight(1f))
        }
    }
}

@Composable
private fun PowerCalculatorCard(defaultLoad: Double) {
    var watts by remember { mutableDoubleStateOf(25.0) }
    var load by remember { mutableDoubleStateOf(defaultLoad.coerceIn(2.0, 32.0)) }
    val res = remember(watts, load) { CalculatorEngine.calcPowerFromWatts(watts, load) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LabPanel {
            Text("Audio Power & Rail Estimator", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Text("Estimate minimum split supply rail (±V) and peak speaker current", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ParameterStepperSlider(
                    label = "Target RMS Power",
                    valueText = "${watts.toInt()} W",
                    value = watts.toFloat(),
                    range = 1f..250f,
                    step = 5f,
                    accent = CopperAmber,
                    testTagPrefix = "pwr_watts",
                    onValueChange = { watts = it.toDouble() }
                )
                ParameterStepperSlider(
                    label = "Speaker Load (RL)",
                    valueText = "${load.toInt()} Ω",
                    value = load.toFloat(),
                    range = 2f..32f,
                    step = 2f,
                    accent = PhosphorTeal,
                    testTagPrefix = "pwr_load",
                    onValueChange = { load = it.toDouble() }
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile("Rec. Split Rail", "±${String.format(java.util.Locale.US, "%.0f", res.recommendedRailV)} V", "Includes 4V drop margin", CopperAmber, Modifier.weight(1f))
            MetricTile("Output Vrms", "${String.format(java.util.Locale.US, "%.1f", res.vrms)} V", "${String.format(java.util.Locale.US, "%.1f", res.vpp)} Vpp", PhosphorTeal, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile("RMS Current", "${String.format(java.util.Locale.US, "%.2f", res.irms)} A", "Peak: ${String.format(java.util.Locale.US, "%.2f", res.irms * 1.414)} A", PhaseBlue, Modifier.weight(1f))
            MetricTile("Level (dBV)", "${String.format(java.util.Locale.US, "%+.1f", res.gainDbFrom1V)} dBV", "Ref 1.0 Vrms", SafeEmerald, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ThermalCalculatorCard(defaultPd: Double) {
    var pd by remember { mutableDoubleStateOf(defaultPd.coerceIn(1.0, 120.0)) }
    var tjMax by remember { mutableDoubleStateOf(150.0) }
    var ambient by remember { mutableDoubleStateOf(30.0) }
    var rthJc by remember { mutableDoubleStateOf(1.0) }

    val res = remember(pd, tjMax, ambient, rthJc) {
        CalculatorEngine.calcHeatsink(pd, tjMax, ambient, rthJc, 0.5)
    }
    val statusColor = when {
        res.requiredHeatsinkRth <= 0.0 -> AlertCoral
        res.requiredHeatsinkRth < 1.2 -> CopperAmber
        else -> SafeEmerald
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LabPanel {
            Text("Heatsink Thermal Calculator", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Text("Assumes 0.5 °C/W mica/sil-pad interface resistance (Rθcs)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ParameterStepperSlider(
                    label = "Power Dissipation (Pd)",
                    valueText = "${String.format(java.util.Locale.US, "%.1f", pd)} W",
                    value = pd.toFloat(),
                    range = 1f..120f,
                    step = 2f,
                    accent = AlertCoral,
                    testTagPrefix = "th_pd",
                    onValueChange = { pd = it.toDouble() }
                )
                ParameterStepperSlider(
                    label = "Ambient Temp (Ta)",
                    valueText = "${ambient.toInt()} °C",
                    value = ambient.toFloat(),
                    range = 20f..60f,
                    step = 5f,
                    accent = CopperAmber,
                    testTagPrefix = "th_ta",
                    onValueChange = { ambient = it.toDouble() }
                )
                ParameterStepperSlider(
                    label = "Junction-Case (Rθjc)",
                    valueText = "${String.format(java.util.Locale.US, "%.1f", rthJc)} °C/W",
                    value = rthJc.toFloat(),
                    range = 0.5f..5.0f,
                    step = 0.2f,
                    accent = PhaseBlue,
                    testTagPrefix = "th_rthjc",
                    onValueChange = { rthJc = it.toDouble() }
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile(
                "Max Sink Rθsa",
                if (res.requiredHeatsinkRth <= 0) "N/A" else "${String.format(java.util.Locale.US, "%.2f", res.requiredHeatsinkRth)} °C/W",
                "Lower = bigger heatsink",
                statusColor,
                Modifier.weight(1f)
            )
            MetricTile(
                "Total Budget",
                "${String.format(java.util.Locale.US, "%.2f", res.requiredTotalRth)} °C/W",
                "Tj max ${tjMax.toInt()}°C",
                PhosphorTeal,
                Modifier.weight(1f)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(statusColor.copy(alpha = 0.12f))
                .border(1.dp, statusColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(res.statusLabel, style = MaterialTheme.typography.titleSmall, color = statusColor)
                LinearProgressIndicator(
                    progress = { (res.marginPercent / 100.0).toFloat() },
                    color = statusColor,
                    trackColor = LabOutline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }
        }
    }
}

@Composable
private fun ZobelCalculatorCard(defaultLoad: Double) {
    var load by remember { mutableDoubleStateOf(defaultLoad.coerceIn(4.0, 16.0)) }
    var voiceCoilMh by remember { mutableDoubleStateOf(0.8) }
    val res = remember(load, voiceCoilMh) { CalculatorEngine.calcZobel(load, voiceCoilMh) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LabPanel {
            Text("Output Zobel Network", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Text("Prevents ultrasonic oscillation by neutralizing speaker voice-coil inductance", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ParameterStepperSlider(
                    label = "Speaker Impedance",
                    valueText = "${load.toInt()} Ω",
                    value = load.toFloat(),
                    range = 4f..16f,
                    step = 2f,
                    accent = CopperAmber,
                    testTagPrefix = "zob_rl",
                    onValueChange = { load = it.toDouble() }
                )
                ParameterStepperSlider(
                    label = "Voice Coil Inductance",
                    valueText = "${String.format(java.util.Locale.US, "%.2f", voiceCoilMh)} mH",
                    value = voiceCoilMh.toFloat(),
                    range = 0.1f..3.0f,
                    step = 0.1f,
                    accent = PhaseBlue,
                    testTagPrefix = "zob_le",
                    onValueChange = { voiceCoilMh = it.toDouble() }
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile("Rz (2W–5W)", CircuitEngine.formatOhms(res.rZobelE24), "Exact: ${CircuitEngine.formatOhms(res.rZobelExact)}", CopperAmber, Modifier.weight(1f))
            MetricTile("Cz Film Cap", "${String.format(java.util.Locale.US, "%.0f", res.cZobelNf)} nF", "Corner: ${String.format(java.util.Locale.US, "%.1f", res.cornerFreqKhz)} kHz", PhaseBlue, Modifier.weight(1f))
        }
    }
}
