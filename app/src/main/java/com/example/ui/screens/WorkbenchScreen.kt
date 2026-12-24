package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CircuitPresets
import com.example.data.model.AlertSeverity
import com.example.data.model.CircuitAnalysisResult
import com.example.data.model.CircuitParameters
import com.example.data.model.PartCategory
import com.example.data.model.RecommendedComponent
import com.example.data.model.SafetyAlert
import com.example.domain.CircuitEngine
import com.example.ui.components.FrequencyResponseChart
import com.example.ui.components.LabPanel
import com.example.ui.components.MetricTile
import com.example.ui.components.ParameterStepperSlider
import com.example.ui.components.SchematicCard
import com.example.ui.components.SpecBadge
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.CopperAmber
import com.example.ui.theme.LabBackground
import com.example.ui.theme.LabOutline
import com.example.ui.theme.LabOutlineSubtle
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.OnPhosphorTeal
import com.example.ui.theme.PhaseBlue
import com.example.ui.theme.PhosphorTeal
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun WorkbenchScreen(
    params: CircuitParameters,
    analysis: CircuitAnalysisResult,
    showPhase: Boolean,
    savedCount: Int,
    onSelectPreset: (CircuitParameters) -> Unit,
    onUpdateParams: ((CircuitParameters) -> CircuitParameters) -> Unit,
    onTogglePhase: () -> Unit,
    onApplyRecommendedCaps: () -> Unit,
    onResetPreset: () -> Unit,
    onSaveDesign: (String) -> Unit,
    onOpenSavedDesigns: () -> Unit,
    onInspectTransistor: (String) -> Unit,
    onEditVoltage: () -> Unit,
    onEditPower: () -> Unit,
    onExpandSchematic: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    var saveName by remember(params.id) { mutableStateOf("${params.topology.shortName} ${params.supplyVoltage.toInt()}V") }
    var expandTuning by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Pre-built Circuit Preset Strip
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PRE-BUILT TOPOLOGIES",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    TextButton(
                        onClick = onOpenSavedDesigns,
                        modifier = Modifier.testTag("open_saved_designs_btn")
                    ) {
                        Icon(
                            Icons.Outlined.BookmarkBorder,
                            contentDescription = null,
                            tint = CopperAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Saved ($savedCount)",
                            style = MonoMetricSmall,
                            color = CopperAmber
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircuitPresets.all.forEach { preset ->
                        val selected = params.id == preset.id
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectPreset(preset) },
                            label = {
                                Text(
                                    text = preset.topology.shortName,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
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
                            modifier = Modifier.testTag("preset_${preset.id}")
                        )
                    }
                }
            }
        }

        // Live Vector Schematic with Biasing Components & Editable Rail/Power
        item {
            SchematicCard(
                params = params,
                nodes = analysis.schematicNodes,
                recommendations = analysis.recommendations,
                outputWatts = analysis.outputRmsWatts,
                isClipping = analysis.isClipping,
                onEditVoltage = onEditVoltage,
                onEditPower = onEditPower,
                onExpand = onExpandSchematic
            )
        }

        // Key Telemetry Metrics Grid (2 x 2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val powerLabel = if (analysis.outputRmsWatts < 1.0) {
                        "${String.format(java.util.Locale.US, "%.0f", analysis.outputRmsWatts * 1000.0)} mW"
                    } else {
                        "${String.format(java.util.Locale.US, "%.1f", analysis.outputRmsWatts)} W"
                    }
                    MetricTile(
                        label = "Output RMS",
                        value = powerLabel,
                        subtext = "Max: ${String.format(java.util.Locale.US, "%.1f", analysis.maxUnclippedWatts)}W @ ${CircuitEngine.formatOhms(params.loadOhms)}",
                        accent = if (analysis.isClipping) AlertCoral else CopperAmber,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Voltage Gain",
                        value = "${String.format(java.util.Locale.US, "%.1f", analysis.midbandGainDb)} dB",
                        subtext = "${String.format(java.util.Locale.US, "%.1f", analysis.voltageGainLinear)}× (${String.format(java.util.Locale.US, "%.1f", analysis.outputVpp)} Vpp)",
                        accent = PhosphorTeal,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricTile(
                        label = "Dissipation",
                        value = "${String.format(java.util.Locale.US, "%.1f", analysis.dissipationWatts)} W",
                        subtext = "Eff: ${String.format(java.util.Locale.US, "%.0f", analysis.efficiencyPercent)}% • Req ≥${analysis.requiredVceo.toInt()}V",
                        accent = if (analysis.dissipationWatts > 25.0) AlertCoral else PhaseBlue,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "Headroom",
                        value = if (analysis.isClipping) "CLIP" else "${analysis.clippingHeadroomPercent.toInt()}%",
                        subtext = "Max ${String.format(java.util.Locale.US, "%.1f", analysis.maxUnclippedVpp)} Vpp",
                        accent = if (analysis.isClipping) AlertCoral else SafeEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Active Safety Alerts
        if (analysis.alerts.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    analysis.alerts.forEach { alert ->
                        AlertBanner(alert)
                    }
                }
            }
        }

        // Real-Time Vico Frequency Response Graph
        item {
            FrequencyResponseChart(
                points = analysis.frequencyCurve,
                midbandGainDb = analysis.midbandGainDb,
                lowCutoffHz = analysis.lowCutoffHz,
                highCutoffHz = analysis.highCutoffHz,
                isClipping = analysis.isClipping,
                showPhase = showPhase,
                onTogglePhase = onTogglePhase
            )
        }

        // Editable Supply Voltages & Circuit Controls
        item {
            LabPanel {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Editable Supply & Parameters",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = if (params.topology.isDualSupply) "Dual split rail (±Vcc)" else "Single rail (+Vcc)",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    TextButton(
                        onClick = { expandTuning = !expandTuning },
                        modifier = Modifier.testTag("toggle_tuning_btn")
                    ) {
                        Text(if (expandTuning) "Hide" else "Show", color = PhosphorTeal, style = MonoMetricSmall)
                    }
                }

                AnimatedVisibility(visible = expandTuning) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Spacer(Modifier.height(6.dp))
                        val railText = if (params.topology.isDualSupply) {
                            "±${String.format(java.util.Locale.US, "%.1f", params.supplyVoltage)} V"
                        } else {
                            "+${String.format(java.util.Locale.US, "%.1f", params.supplyVoltage)} V"
                        }
                        ParameterStepperSlider(
                            label = "Supply Voltage",
                            valueText = railText,
                            value = params.supplyVoltage.toFloat(),
                            range = params.minSupplyVoltage.toFloat()..params.maxSupplyVoltage.toFloat(),
                            step = 1f,
                            accent = CopperAmber,
                            testTagPrefix = "supply_voltage",
                            onValueChange = { v -> onUpdateParams { it.copy(supplyVoltage = v.toDouble()) } }
                        )

                        // Quick Load Impedance Presets
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "LOAD IMPEDANCE (RL)",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(4.0, 6.0, 8.0, 16.0, 32.0, 600.0, 10000.0).forEach { ohms ->
                                    val sel = kotlin.math.abs(params.loadOhms - ohms) < 0.5
                                    FilterChip(
                                        selected = sel,
                                        onClick = { onUpdateParams { it.copy(loadOhms = ohms) } },
                                        label = {
                                            Text(
                                                CircuitEngine.formatOhms(ohms),
                                                style = MonoMetricSmall
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = CopperAmber.copy(alpha = 0.2f),
                                            selectedLabelColor = CopperAmber,
                                            labelColor = TextSecondary
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = sel,
                                            borderColor = LabOutline,
                                            selectedBorderColor = CopperAmber
                                        ),
                                        modifier = Modifier.testTag("load_${ohms.toInt()}")
                                    )
                                }
                            }
                        }

                        ParameterStepperSlider(
                            label = "Target Gain",
                            valueText = "${String.format(java.util.Locale.US, "%.1f", params.targetGainDb)} dB",
                            value = params.targetGainDb.toFloat(),
                            range = 6f..40f,
                            step = 1f,
                            accent = PhosphorTeal,
                            testTagPrefix = "target_gain",
                            onValueChange = { v -> onUpdateParams { it.copy(targetGainDb = v.toDouble()) } }
                        )

                        ParameterStepperSlider(
                            label = "Input Signal",
                            valueText = "${params.inputMvRms.toInt()} mVrms",
                            value = params.inputMvRms.toFloat(),
                            range = 10f..2000f,
                            step = 25f,
                            accent = PhosphorTeal,
                            testTagPrefix = "input_mv",
                            onValueChange = { v -> onUpdateParams { it.copy(inputMvRms = v.toDouble()) } }
                        )

                        ParameterStepperSlider(
                            label = "Input Cap (Cin)",
                            valueText = CircuitEngine.formatCapUf(params.inputCapUf),
                            value = params.inputCapUf.toFloat(),
                            range = 0.1f..47f,
                            step = 0.5f,
                            accent = PhaseBlue,
                            testTagPrefix = "cin_cap",
                            onValueChange = { v -> onUpdateParams { it.copy(inputCapUf = v.toDouble()) } }
                        )

                        val coutMax = if (params.id == "jlh_1969") 4700f else 470f
                        val coutStep = if (params.id == "jlh_1969") 100f else 10f
                        ParameterStepperSlider(
                            label = "Output / Bypass Cap",
                            valueText = CircuitEngine.formatCapUf(params.outputCapUf),
                            value = params.outputCapUf.toFloat(),
                            range = 1f..coutMax,
                            step = coutStep,
                            accent = PhaseBlue,
                            testTagPrefix = "cout_cap",
                            onValueChange = { v -> onUpdateParams { it.copy(outputCapUf = v.toDouble()) } }
                        )

                        ParameterStepperSlider(
                            label = "HF Comp Cap (Cdom)",
                            valueText = "${params.compCapPf.toInt()} pF",
                            value = params.compCapPf.toFloat(),
                            range = 10f..470f,
                            step = 10f,
                            accent = PhaseBlue,
                            testTagPrefix = "comp_cap",
                            onValueChange = { v -> onUpdateParams { it.copy(compCapPf = v.toDouble()) } }
                        )

                        // Action Buttons Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onResetPreset,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reset_preset_btn")
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Reset", style = MaterialTheme.typography.labelMedium)
                            }
                            Button(
                                onClick = {
                                    saveName = "${params.topology.shortName} ${params.supplyVoltage.toInt()}V"
                                    showSaveDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PhosphorTeal,
                                    contentColor = OnPhosphorTeal
                                ),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .testTag("save_design_btn")
                            ) {
                                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.save_design), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // Active Transistor Quick Substitution Card
        item {
            LabPanel(
                modifier = Modifier
                    .clickable { onInspectTransistor(params.primaryTransistor) }
                    .testTag("inspect_active_transistor_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PhosphorTeal.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Memory,
                                contentDescription = null,
                                tint = PhosphorTeal,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "ACTIVE PART • ${params.primaryTransistor}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PhosphorTeal
                            )
                            Text(
                                text = "Tap for pinout, datasheet & substitutes",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    Icon(
                        Icons.Outlined.SwapHoriz,
                        contentDescription = "Find substitutes",
                        tint = CopperAmber,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Component Value Recommendations
        item {
            LabPanel {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.recommended_parts),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Snapped to real E24 resistors & standard caps",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    TextButton(
                        onClick = onApplyRecommendedCaps,
                        modifier = Modifier.testTag("apply_recommended_caps_btn")
                    ) {
                        Icon(
                            Icons.Outlined.AutoFixHigh,
                            contentDescription = null,
                            tint = PhosphorTeal,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Tune Caps", style = MonoMetricSmall, color = PhosphorTeal)
                    }
                }
                Spacer(Modifier.height(8.dp))
                analysis.recommendations.forEachIndexed { idx, rec ->
                    RecommendationRow(rec)
                    if (idx != analysis.recommendations.lastIndex) {
                        HorizontalDivider(color = LabOutlineSubtle, thickness = 1.dp)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Save Circuit Snapshot", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Saves your edited voltage rail, load impedance, gain, and capacitor values locally.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = saveName,
                        onValueChange = { saveName = it },
                        singleLine = true,
                        label = { Text("Design Name") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_design_name_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveDesign(saveName)
                        showSaveDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PhosphorTeal, contentColor = OnPhosphorTeal),
                    modifier = Modifier.testTag("confirm_save_design_btn")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun AlertBanner(alert: SafetyAlert) {
    val isCrit = alert.severity == AlertSeverity.CRITICAL
    val col = if (isCrit) AlertCoral else CopperAmber
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(col.copy(alpha = 0.12f))
            .border(1.dp, col.copy(alpha = 0.45f), MaterialTheme.shapes.medium)
            .padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = if (isCrit) Icons.Outlined.ErrorOutline else Icons.Outlined.WarningAmber,
            contentDescription = null,
            tint = col,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = alert.title,
                style = MaterialTheme.typography.titleSmall,
                color = col
            )
            Text(
                text = alert.detail,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary.copy(alpha = 0.9f)
            )
        }
    }
}

@Composable
private fun RecommendationRow(rec: RecommendedComponent) {
    val badgeColor: Color = when (rec.category) {
        PartCategory.RESISTOR -> CopperAmber
        PartCategory.CAPACITOR -> PhaseBlue
        PartCategory.TRANSISTOR -> PhosphorTeal
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            SpecBadge(text = rec.designator, color = badgeColor)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = rec.role,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Exact: ${rec.exactLabel} • ${rec.rating}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = rec.standardLabel,
                style = MonoMetricMedium,
                color = badgeColor
            )
            if (kotlin.math.abs(rec.errorPercent) >= 0.1) {
                Text(
                    text = String.format(java.util.Locale.US, "%+.1f%% err", rec.errorPercent),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }
    }
}
