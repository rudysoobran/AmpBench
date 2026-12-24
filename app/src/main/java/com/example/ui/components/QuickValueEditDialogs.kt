package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CircuitParameters
import com.example.ui.theme.CopperAmber
import com.example.ui.theme.LabOutline
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.OnPhosphorTeal
import com.example.ui.theme.PhosphorTeal
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.sqrt

@Composable
fun EditVoltageDialog(
    params: CircuitParameters,
    onApply: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember(params.supplyVoltage) {
        mutableStateOf(String.format(Locale.US, "%.1f", params.supplyVoltage))
    }
    val parsed = text.toDoubleOrNull()
    val valid = parsed != null && parsed >= 3.0 && parsed <= 120.0
    val railPrefix = if (params.topology.isDualSupply) "±" else "+"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (params.topology.isDualSupply) "Edit Split Supply (±V)" else "Edit Supply Voltage (+Vcc)",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter rail voltage (${params.minSupplyVoltage.toInt()}V – ${params.maxSupplyVoltage.toInt()}V recommended). The Bode plot, node voltages, and E24 biasing parts update immediately.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    label = { Text("Voltage ($railPrefix V)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = text.isNotEmpty() && !valid,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voltage_dialog_input")
                )
                val presets = listOf(12.0, 15.0, 24.0, 35.0, 45.0, 60.0)
                    .filter { it >= params.minSupplyVoltage - 1 && it <= params.maxSupplyVoltage + 5 }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = parsed != null && kotlin.math.abs(parsed - preset) < 0.2,
                            onClick = { text = String.format(Locale.US, "%.0f", preset) },
                            label = { Text("$railPrefix${preset.toInt()}V", style = MonoMetricSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CopperAmber.copy(alpha = 0.2f),
                                selectedLabelColor = CopperAmber,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = parsed != null && kotlin.math.abs(parsed - preset) < 0.2,
                                borderColor = LabOutline,
                                selectedBorderColor = CopperAmber
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val v = (parsed ?: params.supplyVoltage).coerceIn(params.minSupplyVoltage, params.maxSupplyVoltage)
                    onApply(v)
                    onDismiss()
                },
                enabled = valid,
                colors = ButtonDefaults.buttonColors(containerColor = CopperAmber, contentColor = OnPhosphorTeal),
                modifier = Modifier.testTag("voltage_dialog_apply")
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
fun EditPowerOutputDialog(
    params: CircuitParameters,
    currentWatts: Double,
    onApply: (targetWatts: Double, autoSizeRail: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember(currentWatts) {
        mutableStateOf(
            if (currentWatts < 1.0) String.format(Locale.US, "%.2f", currentWatts)
            else String.format(Locale.US, "%.1f", currentWatts)
        )
    }
    var autoSizeRail by remember { mutableStateOf(true) }
    val parsed = text.toDoubleOrNull()
    val valid = parsed != null && parsed >= 0.01 && parsed <= 500.0
    val neededPeakV = parsed?.let { sqrt(it * params.loadOhms) * sqrt(2.0) }
    val neededRail = neededPeakV?.let {
        if (params.topology.isDualSupply) it + 3.5 else (it + 3.0) * 2.0
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text("Edit Target Output Power", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Set RMS power into ${params.loadOhms.toInt()} Ω load. Updates drive voltage, clipping status, dissipation, and Bode plot headroom.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    label = { Text("Output Power (W rms)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = text.isNotEmpty() && !valid,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("power_dialog_input")
                )
                if (neededRail != null && valid) {
                    val railLabel = if (params.topology.isDualSupply) "±${String.format(Locale.US, "%.1f", neededRail)}V" else "+${String.format(Locale.US, "%.1f", neededRail)}V"
                    Text(
                        text = "Est. min rail for clean swing: $railLabel",
                        style = MonoMetricSmall,
                        color = CopperAmber
                    )
                }
                val presets = if (params.loadOhms > 100.0) {
                    listOf(0.05, 0.25, 0.5, 1.0)
                } else {
                    listOf(5.0, 10.0, 25.0, 50.0, 100.0)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        val label = if (preset < 1.0) "${(preset * 1000).toInt()}mW" else "${preset.toInt()}W"
                        FilterChip(
                            selected = parsed != null && kotlin.math.abs(parsed - preset) < 0.05,
                            onClick = { text = String.format(Locale.US, if (preset < 1.0) "%.2f" else "%.0f", preset) },
                            label = { Text(label, style = MonoMetricSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PhosphorTeal.copy(alpha = 0.2f),
                                selectedLabelColor = PhosphorTeal,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = parsed != null && kotlin.math.abs(parsed - preset) < 0.05,
                                borderColor = LabOutline,
                                selectedBorderColor = PhosphorTeal
                            )
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = autoSizeRail,
                        onCheckedChange = { autoSizeRail = it },
                        colors = CheckboxDefaults.colors(checkedColor = PhosphorTeal)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "Auto-size supply rail to prevent clipping",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val watts = (parsed ?: currentWatts).coerceIn(0.01, 500.0)
                    onApply(watts, autoSizeRail)
                    onDismiss()
                },
                enabled = valid,
                colors = ButtonDefaults.buttonColors(containerColor = PhosphorTeal, contentColor = OnPhosphorTeal),
                modifier = Modifier.testTag("power_dialog_apply")
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
