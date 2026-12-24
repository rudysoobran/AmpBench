package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CircuitAnalysisResult
import com.example.data.model.CircuitParameters
import com.example.domain.CircuitEngine
import com.example.ui.components.SchematicDiagramCanvas
import com.example.ui.components.SpecBadge
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.CopperAmber
import com.example.ui.theme.LabBackground
import com.example.ui.theme.LabOutline
import com.example.ui.theme.LabSurface
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.PhaseBlue
import com.example.ui.theme.PhosphorTeal
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun ExpandedSchematicDialog(
    params: CircuitParameters,
    analysis: CircuitAnalysisResult,
    onEditVoltage: () -> Unit,
    onEditPower: () -> Unit,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var showBiasLabels by remember { mutableStateOf(true) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(LabBackground)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Full-screen Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(LabSurface)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = params.topology.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = "Full-Screen Blueprint • Pinch to zoom, drag to pan",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(
                        selected = showBiasLabels,
                        onClick = { showBiasLabels = !showBiasLabels },
                        label = { Text("Bias", style = MonoMetricSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PhosphorTeal.copy(alpha = 0.2f),
                            selectedLabelColor = PhosphorTeal,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = showBiasLabels,
                            borderColor = LabOutline,
                            selectedBorderColor = PhosphorTeal
                        ),
                        modifier = Modifier.testTag("fullscreen_toggle_bias_labels")
                    )
                    IconButton(
                        onClick = {
                            scale = 1f
                            offset = Offset.Zero
                        },
                        modifier = Modifier.testTag("fullscreen_reset_zoom")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RestartAlt,
                            contentDescription = "Reset zoom",
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_fullscreen_schematic")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Exit full screen schematic",
                            tint = TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Zoomable / Pannable Full-Screen Blueprint Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(LabBackground)
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = newScale
                            offset = if (newScale > 1.01f) offset + pan else Offset.Zero
                        }
                    }
                    .clip(RoundedCornerShape(0.dp))
                    .testTag("fullscreen_schematic_canvas")
            ) {
                SchematicDiagramCanvas(
                    params = params,
                    recommendations = analysis.recommendations,
                    isClipping = analysis.isClipping,
                    showBiasLabels = showBiasLabels,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                )

                // Subtle zoom level pill
                if (scale > 1.02f) {
                    SpecBadge(
                        text = String.format(Locale.US, "%.1f×", scale),
                        color = PhosphorTeal,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                    )
                }
            }

            // Live Node Voltages & Editable Supply / Power Bottom Dock
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(LabSurface)
                    .border(1.dp, LabOutline, RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    analysis.schematicNodes.forEach { node ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(LabBackground)
                                .border(
                                    1.dp,
                                    if (node.isWarning) AlertCoral.copy(alpha = 0.55f) else LabOutline,
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(node.label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                node.voltageText,
                                style = MonoMetricSmall,
                                color = if (node.isWarning) AlertCoral else CopperAmber
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val railText = if (params.topology.isDualSupply) {
                        "±${String.format(Locale.US, "%.1f", params.supplyVoltage)} V"
                    } else {
                        "+${String.format(Locale.US, "%.1f", params.supplyVoltage)} V"
                    }
                    Surface(
                        onClick = onEditVoltage,
                        color = CopperAmber.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, CopperAmber.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .testTag("fullscreen_edit_voltage")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Outlined.Bolt, contentDescription = null, tint = CopperAmber, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Rail: $railText", style = MonoMetricSmall, color = CopperAmber)
                        }
                    }
                    val pwrText = if (analysis.outputRmsWatts < 1.0) {
                        "${String.format(Locale.US, "%.0f", analysis.outputRmsWatts * 1000.0)} mW"
                    } else {
                        "${String.format(Locale.US, "%.1f", analysis.outputRmsWatts)} W"
                    }
                    Surface(
                        onClick = onEditPower,
                        color = (if (analysis.isClipping) AlertCoral else PhosphorTeal).copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, (if (analysis.isClipping) AlertCoral else PhosphorTeal).copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .testTag("fullscreen_edit_power")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Outlined.GraphicEq,
                                contentDescription = null,
                                tint = if (analysis.isClipping) AlertCoral else PhosphorTeal,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Out: $pwrText", style = MonoMetricSmall, color = if (analysis.isClipping) AlertCoral else PhosphorTeal)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Zin: ${CircuitEngine.formatOhms(analysis.inputImpedanceOhms)}", style = MaterialTheme.typography.labelSmall, color = PhaseBlue)
                    Text("Zout: ${CircuitEngine.formatOhms(analysis.outputImpedanceOhms)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text("Min Vceo: ${analysis.requiredVceo.toInt()}V", style = MaterialTheme.typography.labelSmall, color = CopperAmber)
                }
            }
        }
    }
}
