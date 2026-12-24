package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CircuitParameters
import com.example.data.model.CircuitTopology
import com.example.data.model.RecommendedComponent
import com.example.data.model.SchematicNode
import com.example.domain.CircuitEngine
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.CopperAmber
import com.example.ui.theme.LabBackground
import com.example.ui.theme.LabOutline
import com.example.ui.theme.LabOutlineSubtle
import com.example.ui.theme.LabSurface
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.PhaseBlue
import com.example.ui.theme.PhosphorTeal
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun SchematicCard(
    params: CircuitParameters,
    nodes: List<SchematicNode>,
    recommendations: List<RecommendedComponent>,
    outputWatts: Double,
    isClipping: Boolean,
    showBiasLabels: Boolean = true,
    onEditVoltage: (() -> Unit)? = null,
    onEditPower: (() -> Unit)? = null,
    onExpand: (() -> Unit)? = null,
    heightDp: Int = 228,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(LabSurface)
            .border(1.dp, if (isClipping) AlertCoral.copy(alpha = 0.6f) else LabOutline, MaterialTheme.shapes.large)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = params.topology.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1
                )
                Text(
                    text = "Active: ${params.primaryTransistor} • Load: ${CircuitEngine.formatOhms(params.loadOhms)} • Biased",
                    style = MonoMetricSmall,
                    color = PhosphorTeal
                )
            }
            if (onExpand != null) {
                Surface(
                    onClick = onExpand,
                    color = PhosphorTeal.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .border(1.dp, PhosphorTeal.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .testTag("expand_schematic_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Fullscreen,
                            contentDescription = "Open schematic in full screen",
                            tint = PhosphorTeal,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Full Screen",
                            style = MonoMetricSmall,
                            color = PhosphorTeal
                        )
                    }
                }
            }
        }

        // Editable Supply Voltage & Output Power Controls right above schematic
        if (onEditVoltage != null && onEditPower != null) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val railText = if (params.topology.isDualSupply) {
                    "±${String.format(Locale.US, "%.1f", params.supplyVoltage)} V"
                } else {
                    "+${String.format(Locale.US, "%.1f", params.supplyVoltage)} V"
                }
                EditableSpecPill(
                    icon = Icons.Outlined.Bolt,
                    label = "SUPPLY RAIL",
                    value = railText,
                    accent = CopperAmber,
                    testTag = "edit_supply_voltage_btn",
                    onClick = onEditVoltage,
                    modifier = Modifier.weight(1f)
                )
                val pwrText = if (outputWatts < 1.0) {
                    "${String.format(Locale.US, "%.0f", outputWatts * 1000.0)} mW"
                } else {
                    "${String.format(Locale.US, "%.1f", outputWatts)} W"
                }
                EditableSpecPill(
                    icon = Icons.Outlined.GraphicEq,
                    label = "POWER OUTPUT",
                    value = if (isClipping) "$pwrText (CLIP)" else pwrText,
                    accent = if (isClipping) AlertCoral else PhosphorTeal,
                    testTag = "edit_power_output_btn",
                    onClick = onEditPower,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heightDp.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(LabBackground)
                .border(1.dp, LabOutlineSubtle, RoundedCornerShape(12.dp))
        ) {
            SchematicDiagramCanvas(
                params = params,
                recommendations = recommendations,
                isClipping = isClipping,
                showBiasLabels = showBiasLabels,
                textMeasurer = textMeasurer,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(Modifier.height(8.dp))

        // Live node voltage readout chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            nodes.forEach { node ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (node.isWarning) AlertCoral.copy(alpha = 0.14f) else LabBackground)
                        .border(
                            1.dp,
                            if (node.isWarning) AlertCoral.copy(alpha = 0.5f) else LabOutlineSubtle,
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = node.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (node.isWarning) AlertCoral else TextMuted,
                            maxLines = 1
                        )
                        Text(
                            text = node.voltageText,
                            style = MonoMetricSmall,
                            color = if (node.isWarning) AlertCoral else CopperAmber,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditableSpecPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.10f))
            .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
                Text(value, style = MonoMetricSmall, color = accent, maxLines = 1)
            }
        }
        Icon(
            Icons.Outlined.Edit,
            contentDescription = "Edit $label",
            tint = accent.copy(alpha = 0.85f),
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
fun SchematicDiagramCanvas(
    params: CircuitParameters,
    recommendations: List<RecommendedComponent>,
    isClipping: Boolean,
    showBiasLabels: Boolean,
    textMeasurer: TextMeasurer = rememberTextMeasurer(),
    modifier: Modifier = Modifier
) {
    val valMap = recommendations.associate { rec ->
        rec.designator to rec.standardLabel.substringBefore(" ")
    }
    Canvas(modifier = modifier) {
        drawBlueprintGrid()
        when (params.topology) {
            CircuitTopology.CLASS_A_CE -> drawClassACe(textMeasurer, params, valMap, isClipping, showBiasLabels)
            CircuitTopology.CLASS_AB_PUSH_PULL -> drawClassAb(textMeasurer, params, valMap, isClipping, showBiasLabels)
            CircuitTopology.JLH_CLASS_A -> drawJlh(textMeasurer, params, valMap, isClipping, showBiasLabels)
            CircuitTopology.OPAMP_GAIN -> drawOpAmp(textMeasurer, params, valMap, isClipping, showBiasLabels)
            CircuitTopology.DIFF_PAIR -> drawDiffPair(textMeasurer, params, valMap, isClipping, showBiasLabels)
        }
    }
}

private fun DrawScope.drawBlueprintGrid() {
    val step = 18.dp.toPx()
    var x = step
    while (x < size.width) {
        drawLine(LabOutlineSubtle.copy(alpha = 0.55f), Offset(x, 0f), Offset(x, size.height), 0.7f)
        x += step
    }
    var y = step
    while (y < size.height) {
        drawLine(LabOutlineSubtle.copy(alpha = 0.55f), Offset(0f, y), Offset(size.width, y), 0.7f)
        y += step
    }
}

private fun DrawScope.drawResistorV(x: Float, yTop: Float, yBot: Float, color: Color = TextPrimary) {
    val mid = (yTop + yBot) / 2f
    val rh = 24f.coerceAtMost((yBot - yTop) * 0.62f)
    val startR = mid - rh / 2f
    val endR = mid + rh / 2f
    val amp = 6.5f
    val path = Path().apply {
        moveTo(x, yTop)
        lineTo(x, startR)
        val seg = rh / 6f
        lineTo(x + amp, startR + seg * 0.5f)
        lineTo(x - amp, startR + seg * 1.5f)
        lineTo(x + amp, startR + seg * 2.5f)
        lineTo(x - amp, startR + seg * 3.5f)
        lineTo(x + amp, startR + seg * 4.5f)
        lineTo(x - amp, startR + seg * 5.5f)
        lineTo(x, endR)
        lineTo(x, yBot)
    }
    drawPath(path, color = color, style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawResistorH(xLeft: Float, xRight: Float, y: Float, color: Color = TextPrimary) {
    val mid = (xLeft + xRight) / 2f
    val rw = 26f.coerceAtMost((xRight - xLeft) * 0.62f)
    val s = mid - rw / 2f
    val e = mid + rw / 2f
    val amp = 5.5f
    val seg = rw / 6f
    val path = Path().apply {
        moveTo(xLeft, y)
        lineTo(s, y)
        lineTo(s + seg * 0.5f, y - amp)
        lineTo(s + seg * 1.5f, y + amp)
        lineTo(s + seg * 2.5f, y - amp)
        lineTo(s + seg * 3.5f, y + amp)
        lineTo(s + seg * 4.5f, y - amp)
        lineTo(s + seg * 5.5f, y + amp)
        lineTo(e, y)
        lineTo(xRight, y)
    }
    drawPath(path, color = color, style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawCapH(xCenter: Float, y: Float, gap: Float = 7f, plateH: Float = 16f, color: Color = PhaseBlue) {
    val s = 1.7.dp.toPx()
    drawLine(color, Offset(xCenter - gap / 2f, y - plateH / 2f), Offset(xCenter - gap / 2f, y + plateH / 2f), s, cap = StrokeCap.Round)
    drawLine(color, Offset(xCenter + gap / 2f, y - plateH / 2f), Offset(xCenter + gap / 2f, y + plateH / 2f), s, cap = StrokeCap.Round)
}

private fun DrawScope.drawCapV(x: Float, yCenter: Float, gap: Float = 6f, plateW: Float = 14f, color: Color = PhaseBlue) {
    val s = 1.7.dp.toPx()
    drawLine(color, Offset(x - plateW / 2f, yCenter - gap / 2f), Offset(x + plateW / 2f, yCenter - gap / 2f), s, cap = StrokeCap.Round)
    drawLine(color, Offset(x - plateW / 2f, yCenter + gap / 2f), Offset(x + plateW / 2f, yCenter + gap / 2f), s, cap = StrokeCap.Round)
}

private fun DrawScope.drawDiodeV(x: Float, yCenter: Float, color: Color = CopperAmber) {
    val s = 1.4.dp.toPx()
    val tri = Path().apply {
        moveTo(x - 6f, yCenter - 5f)
        lineTo(x + 6f, yCenter - 5f)
        lineTo(x, yCenter + 5f)
        close()
    }
    drawPath(tri, color.copy(alpha = 0.2f))
    drawPath(tri, color, style = Stroke(s))
    drawLine(color, Offset(x - 6f, yCenter + 5f), Offset(x + 6f, yCenter + 5f), s, StrokeCap.Round)
}

private fun DrawScope.drawNodeDot(x: Float, y: Float, color: Color = TextPrimary) {
    drawCircle(color, radius = 2.6.dp.toPx(), center = Offset(x, y))
}

private fun DrawScope.drawGround(x: Float, y: Float, color: Color = TextMuted) {
    val s = 1.4.dp.toPx()
    drawLine(color, Offset(x, y), Offset(x, y + 6f), s)
    drawLine(color, Offset(x - 9f, y + 6f), Offset(x + 9f, y + 6f), s, cap = StrokeCap.Round)
    drawLine(color, Offset(x - 5.5f, y + 10.5f), Offset(x + 5.5f, y + 10.5f), s, cap = StrokeCap.Round)
    drawLine(color, Offset(x - 2f, y + 15f), Offset(x + 2f, y + 15f), s, cap = StrokeCap.Round)
}

private fun DrawScope.drawBjt(cx: Float, cy: Float, r: Float = 16f, isPnp: Boolean = false, color: Color = PhosphorTeal) {
    val s = 1.6.dp.toPx()
    drawCircle(color.copy(alpha = 0.08f), radius = r, center = Offset(cx, cy))
    drawCircle(color.copy(alpha = 0.72f), radius = r, center = Offset(cx, cy), style = Stroke(width = 1.1.dp.toPx()))
    val bx = cx - r * 0.25f
    drawLine(color, Offset(bx, cy - r * 0.48f), Offset(bx, cy + r * 0.48f), s * 1.15f, cap = StrokeCap.Round)
    drawLine(color, Offset(bx, cy - r * 0.2f), Offset(cx + r * 0.42f, cy - r * 0.65f), s)
    drawLine(color, Offset(bx, cy + r * 0.2f), Offset(cx + r * 0.42f, cy + r * 0.65f), s)
    val ax = if (isPnp) bx + 5f else cx + r * 0.34f
    val ay = if (isPnp) cy + r * 0.28f else cy + r * 0.56f
    drawCircle(color, radius = 2.6f, center = Offset(ax, ay))
}

private fun DrawScope.drawSpeaker(x: Float, y: Float, color: Color = CopperAmber) {
    val s = 1.5.dp.toPx()
    drawRect(color.copy(alpha = 0.14f), Offset(x - 5f, y - 8f), Size(7f, 16f))
    drawRect(color, Offset(x - 5f, y - 8f), Size(7f, 16f), style = Stroke(s))
    val cone = Path().apply {
        moveTo(x + 2f, y - 8f)
        lineTo(x + 12f, y - 14f)
        lineTo(x + 12f, y + 14f)
        lineTo(x + 2f, y + 8f)
        close()
    }
    drawPath(cone, color, style = Stroke(s, join = StrokeJoin.Round))
}

private fun DrawScope.drawLabel(measurer: TextMeasurer, text: String, x: Float, y: Float, color: Color = TextMuted, sizeSp: Float = 8.2f) {
    val layout = measurer.measure(text, MonoMetricSmall.copy(fontSize = sizeSp.sp, color = color))
    drawText(layout, topLeft = Offset(x, y))
}

private fun DrawScope.drawClassACe(
    measurer: TextMeasurer,
    p: CircuitParameters,
    vals: Map<String, String>,
    isClipping: Boolean,
    showLabels: Boolean
) {
    val w = size.width
    val h = size.height
    val wire = TextPrimary.copy(alpha = 0.8f)
    val stroke = 1.4.dp.toPx()
    val railY = h * 0.15f
    val gndY = h * 0.84f
    val midY = h * 0.50f
    val divX = w * 0.28f
    val qx = w * 0.50f
    val colX = qx + 7f
    val ceX = qx + w * 0.14f

    // Supply rail
    drawLine(CopperAmber, Offset(w * 0.16f, railY), Offset(w * 0.78f, railY), stroke * 1.2f)
    drawLabel(measurer, "+${p.supplyVoltage.toInt()}V", w * 0.03f, railY - 6.dp.toPx(), CopperAmber, 9f)

    // Input coupling Cin
    drawLabel(measurer, "IN", w * 0.03f, midY - 6.dp.toPx(), PhosphorTeal, 8.5f)
    drawLine(wire, Offset(w * 0.09f, midY), Offset(w * 0.17f - 4f, midY), stroke)
    drawCapH(w * 0.17f, midY, color = PhaseBlue)
    if (showLabels) drawLabel(measurer, "Cin ${CircuitEngine.formatCapUf(p.inputCapUf)}", w * 0.09f, midY + 12f, PhaseBlue)
    drawLine(wire, Offset(w * 0.17f + 4f, midY), Offset(qx - 19f, midY), stroke)

    // Voltage-Divider Bias R1 / R2
    drawNodeDot(divX, railY, CopperAmber)
    drawResistorV(divX, railY, midY, wire)
    if (showLabels) drawLabel(measurer, "R1 ${vals["R1"] ?: ""}", divX + 9f, (railY + midY) / 2f - 6f, CopperAmber)
    drawNodeDot(divX, midY, PhosphorTeal)
    drawResistorV(divX, midY, gndY, wire)
    if (showLabels) drawLabel(measurer, "R2 ${vals["R2"] ?: ""}", divX + 9f, (midY + gndY) / 2f - 6f, CopperAmber)
    drawGround(divX, gndY)

    // Active NPN Q1
    drawBjt(qx, midY, r = 17f, isPnp = false, color = if (isClipping) AlertCoral else PhosphorTeal)
    drawLabel(measurer, "Q1 ${p.primaryTransistor}", qx - 32f, midY - 30f, if (isClipping) AlertCoral else PhosphorTeal)

    // Collector Load Rc & Emitter Bias Re
    drawNodeDot(colX, railY, CopperAmber)
    drawResistorV(colX, railY, midY - 12f, wire)
    if (showLabels) drawLabel(measurer, "Rc ${vals["Rc"] ?: ""}", colX + 9f, (railY + midY - 12f) / 2f - 6f, TextPrimary)
    val veY = midY + 12f
    drawResistorV(colX, veY, gndY, wire)
    if (showLabels) drawLabel(measurer, "Re ${vals["Re"] ?: ""}", colX - 44f, (veY + gndY) / 2f - 4f, CopperAmber)
    drawGround(colX, gndY)

    // Emitter Bypass Capacitor Ce in parallel with Re
    drawNodeDot(colX, veY + 4f, PhaseBlue)
    drawLine(wire, Offset(colX, veY + 4f), Offset(ceX, veY + 4f), stroke)
    val ceMidY = (veY + 4f + gndY) / 2f
    drawLine(wire, Offset(ceX, veY + 4f), Offset(ceX, ceMidY - 3f), stroke)
    drawCapV(ceX, ceMidY, color = PhaseBlue)
    drawLine(wire, Offset(ceX, ceMidY + 3f), Offset(ceX, gndY), stroke)
    drawGround(ceX, gndY)
    if (showLabels) drawLabel(measurer, "Ce", ceX + 9f, ceMidY - 6f, PhaseBlue)

    // Output coupling Cout & RL
    val outY = railY + (midY - railY) * 0.62f
    drawNodeDot(colX, outY, CopperAmber)
    val capOutX = w * 0.72f
    drawLine(wire, Offset(colX, outY), Offset(capOutX - 4f, outY), stroke)
    drawCapH(capOutX, outY, color = PhaseBlue)
    if (showLabels) drawLabel(measurer, "Cout ${CircuitEngine.formatCapUf(p.outputCapUf)}", capOutX - 24f, outY - 20f, PhaseBlue)
    drawLine(wire, Offset(capOutX + 4f, outY), Offset(w * 0.87f, outY), stroke)
    drawResistorV(w * 0.87f, outY, gndY, CopperAmber)
    if (showLabels) drawLabel(measurer, "RL", w * 0.90f, (outY + gndY) / 2f - 6f, CopperAmber)
    drawGround(w * 0.87f, gndY)
    drawLabel(measurer, "OUT", w * 0.83f, outY - 16f, CopperAmber)
}

private fun DrawScope.drawClassAb(
    measurer: TextMeasurer,
    p: CircuitParameters,
    vals: Map<String, String>,
    isClipping: Boolean,
    showLabels: Boolean
) {
    val w = size.width
    val h = size.height
    val wire = TextPrimary.copy(alpha = 0.78f)
    val stroke = 1.3.dp.toPx()
    val railPos = h * 0.13f
    val railNeg = h * 0.85f
    val midY = h * 0.49f

    // Split supply rails
    drawLine(CopperAmber, Offset(w * 0.16f, railPos), Offset(w * 0.76f, railPos), stroke * 1.25f)
    drawLine(PhaseBlue, Offset(w * 0.16f, railNeg), Offset(w * 0.76f, railNeg), stroke * 1.25f)
    drawLabel(measurer, "+${p.supplyVoltage.toInt()}V", w * 0.02f, railPos - 5.dp.toPx(), CopperAmber, 8.8f)
    drawLabel(measurer, "-${p.supplyVoltage.toInt()}V", w * 0.02f, railNeg - 5.dp.toPx(), PhaseBlue, 8.8f)

    // Input coupling + Rin bias to ground
    val rinX = w * 0.18f
    drawLabel(measurer, "IN", w * 0.02f, midY - 6.dp.toPx(), PhosphorTeal)
    drawLine(wire, Offset(w * 0.07f, midY), Offset(w * 0.12f - 3f, midY), stroke)
    drawCapH(w * 0.12f, midY, color = PhaseBlue)
    drawLine(wire, Offset(w * 0.12f + 3f, midY), Offset(w * 0.23f, midY), stroke)
    drawNodeDot(rinX, midY, PhosphorTeal)
    drawResistorV(rinX, midY, midY + 42f, wire)
    drawGround(rinX, midY + 42f)
    if (showLabels) {
        drawLabel(measurer, "Cin", w * 0.09f, midY - 19f, PhaseBlue, 7.5f)
        drawLabel(measurer, "Rin", rinX + 8f, midY + 18f, TextMuted, 7.5f)
    }

    // Diff pair + VAS + Tail bias
    val diffX = w * 0.27f
    drawBjt(diffX, midY, r = 13f, isPnp = true, color = PhosphorTeal)
    drawResistorV(diffX + 5f, railPos, midY - 9f, wire)
    drawResistorV(diffX + 5f, midY + 9f, railNeg, CopperAmber)
    if (showLabels) {
        drawLabel(measurer, "Q1/2", diffX - 16f, midY - 25f, PhosphorTeal, 7.4f)
        drawLabel(measurer, "Rtail", diffX + 12f, midY + 28f, CopperAmber, 7.3f)
    }

    // VAS stage Q3 with Miller Compensation Cap Cdom
    val vasX = w * 0.42f
    drawLine(wire, Offset(diffX + 5f, railPos + 20f), Offset(vasX - 13f, h * 0.64f), stroke)
    drawBjt(vasX, h * 0.64f, r = 12.5f, isPnp = false, color = CopperAmber)
    // Miller Cdom bridging B-C of VAS
    drawLine(PhaseBlue, Offset(vasX - 12f, h * 0.64f - 18f), Offset(vasX + 5f, h * 0.64f - 18f), stroke)
    drawCapH(vasX - 4f, h * 0.64f - 18f, gap = 5f, plateH = 10f, color = PhaseBlue)
    if (showLabels) drawLabel(measurer, "Cdom ${p.compCapPf.toInt()}pF", vasX - 24f, h * 0.64f - 33f, PhaseBlue, 7.1f)

    // Vbe Multiplier Bias Servo (Qbias + Rb1/Rb2)
    val servoX = w * 0.49f
    drawLine(wire, Offset(vasX + 5f, h * 0.64f - 8f), Offset(servoX, h * 0.56f), stroke)
    drawLine(wire, Offset(servoX, h * 0.34f), Offset(servoX, h * 0.56f), stroke)
    drawRoundRect(
        color = CopperAmber.copy(alpha = 0.14f),
        topLeft = Offset(servoX - 14f, h * 0.39f),
        size = Size(28f, h * 0.17f),
        cornerRadius = CornerRadius(5f, 5f)
    )
    drawRoundRect(
        color = CopperAmber,
        topLeft = Offset(servoX - 14f, h * 0.39f),
        size = Size(28f, h * 0.17f),
        cornerRadius = CornerRadius(5f, 5f),
        style = Stroke(1.1.dp.toPx())
    )
    if (showLabels) {
        drawLabel(measurer, "Vbe", servoX - 10f, h * 0.41f, CopperAmber, 7f)
        drawLabel(measurer, "BIAS", servoX - 11f, h * 0.48f, CopperAmber, 6.8f)
    }

    // Upper current load to +Vcc
    drawResistorV(servoX, railPos, h * 0.34f, wire)
    if (showLabels) drawLabel(measurer, "Rdrv", servoX + 9f, railPos + 14f, TextMuted, 7.2f)

    // Output complementary push-pull pair
    val ox = w * 0.65f
    drawLine(wire, Offset(servoX, h * 0.34f), Offset(ox - 16f, h * 0.30f), stroke)
    drawLine(wire, Offset(servoX, h * 0.56f), Offset(ox - 16f, h * 0.68f), stroke)
    drawBjt(ox, h * 0.30f, r = 15f, isPnp = false, color = if (isClipping) AlertCoral else PhosphorTeal)
    drawBjt(ox, h * 0.68f, r = 15f, isPnp = true, color = if (isClipping) AlertCoral else PhaseBlue)
    drawNodeDot(ox + 6f, railPos, CopperAmber)
    drawNodeDot(ox + 6f, railNeg, PhaseBlue)
    drawLine(wire, Offset(ox + 6f, railPos), Offset(ox + 6f, h * 0.21f), stroke)
    drawLine(wire, Offset(ox + 6f, h * 0.77f), Offset(ox + 6f, railNeg), stroke)
    drawResistorV(ox + 6f, h * 0.39f, midY, wire)
    drawResistorV(ox + 6f, midY, h * 0.59f, wire)
    if (showLabels) {
        drawLabel(measurer, p.primaryTransistor, ox + 17f, h * 0.25f, PhosphorTeal, 7.5f)
        drawLabel(measurer, "0.22Ω", ox + 13f, midY - 14f, TextMuted, 7f)
    }

    // Feedback Rf/Rg/Cfb loop shown cleanly under lower rail region
    val fbY = h * 0.79f
    drawLine(PhaseBlue.copy(alpha = 0.75f), Offset(ox + 6f, midY), Offset(w * 0.76f, midY), stroke)
    drawNodeDot(w * 0.76f, midY, CopperAmber)
    drawLine(PhaseBlue.copy(alpha = 0.55f), Offset(w * 0.76f, midY), Offset(w * 0.76f, fbY), stroke)
    drawResistorH(diffX + 16f, w * 0.76f, fbY, PhaseBlue.copy(alpha = 0.8f))
    if (showLabels) drawLabel(measurer, "Rf ${vals["Rf"] ?: "22k"}  •  Rg ${vals["Rg"] ?: "1.2k"} + Cfb", w * 0.42f, fbY - 14f, PhaseBlue, 7.1f)

    // Output Zobel network (Rz + Cz) to ground
    val zX = w * 0.80f
    drawLine(wire, Offset(w * 0.76f, midY), Offset(w * 0.88f, midY), stroke)
    drawResistorV(zX, midY, midY + 34f, wire)
    drawCapV(zX, midY + 42f, gap = 5f, plateW = 12f, color = PhaseBlue)
    drawLine(wire, Offset(zX, midY + 45f), Offset(zX, midY + 56f), stroke)
    drawGround(zX, midY + 56f)
    if (showLabels) drawLabel(measurer, "Rz/Cz", zX - 18f, midY + 69f, TextMuted, 7f)

    // Speaker load
    drawSpeaker(w * 0.89f, midY, if (isClipping) AlertCoral else CopperAmber)
    drawLine(wire, Offset(w * 0.89f, midY + 15f), Offset(w * 0.89f, railNeg - 18f), stroke)
    drawGround(w * 0.89f, railNeg - 18f)
}

private fun DrawScope.drawJlh(
    measurer: TextMeasurer,
    p: CircuitParameters,
    vals: Map<String, String>,
    isClipping: Boolean,
    showLabels: Boolean
) {
    val w = size.width
    val h = size.height
    val wire = TextPrimary.copy(alpha = 0.78f)
    val stroke = 1.4.dp.toPx()
    val railY = h * 0.14f
    val gndY = h * 0.84f
    val midY = h * 0.49f

    drawLine(CopperAmber, Offset(w * 0.15f, railY), Offset(w * 0.74f, railY), stroke * 1.2f)
    drawLabel(measurer, "+${p.supplyVoltage.toInt()}V", w * 0.03f, railY - 6.dp.toPx(), CopperAmber, 8.8f)

    // Input coupling & Rin bias
    drawLabel(measurer, "IN", w * 0.02f, midY - 6.dp.toPx(), PhosphorTeal)
    drawCapH(w * 0.13f, midY, color = PhaseBlue)
    drawLine(wire, Offset(w * 0.07f, midY), Offset(w * 0.13f - 3f, midY), stroke)
    drawLine(wire, Offset(w * 0.13f + 3f, midY), Offset(w * 0.27f, midY), stroke)
    val rinX = w * 0.20f
    drawNodeDot(rinX, midY, PhosphorTeal)
    drawResistorV(rinX, midY, gndY, wire)
    drawGround(rinX, gndY)
    if (showLabels) {
        drawLabel(measurer, "Cin", w * 0.10f, midY - 19f, PhaseBlue, 7.4f)
        drawLabel(measurer, "Rin", rinX + 8f, midY + 26f, TextMuted, 7.4f)
    }

    // Driver Q1 + Bias divider
    val q1x = w * 0.34f
    drawBjt(q1x, midY, r = 14f, isPnp = true, color = PhaseBlue)
    drawResistorV(q1x + 6f, railY, midY - 10f, wire)
    drawResistorV(q1x + 6f, midY + 10f, gndY, wire)
    drawGround(q1x + 6f, gndY)
    if (showLabels) {
        drawLabel(measurer, "Q1", q1x - 16f, midY - 26f, PhaseBlue, 7.5f)
        drawLabel(measurer, "Rbias", q1x + 13f, railY + 18f, CopperAmber, 7.2f)
    }

    // Bootstrap cap Cboot from output mid-rail back to upper driver bias
    val bootY = h * 0.25f
    drawCapH(w * 0.48f, bootY, gap = 6f, plateH = 12f, color = PhaseBlue)
    drawLine(PhaseBlue, Offset(q1x + 6f, bootY), Offset(w * 0.48f - 3f, bootY), stroke)
    drawLine(PhaseBlue, Offset(w * 0.48f + 3f, bootY), Offset(w * 0.60f, midY), stroke)
    if (showLabels) drawLabel(measurer, "Cboot ${vals["Cboot"] ?: "100µF"}", w * 0.41f, bootY - 18f, PhaseBlue, 7.2f)

    // Totem-pole Class-A outputs
    val qx = w * 0.58f
    drawBjt(qx, h * 0.33f, r = 15f, isPnp = false, color = if (isClipping) AlertCoral else PhosphorTeal)
    drawBjt(qx, h * 0.67f, r = 15f, isPnp = false, color = if (isClipping) AlertCoral else PhosphorTeal)
    drawNodeDot(qx + 6f, railY, CopperAmber)
    drawLine(wire, Offset(qx + 6f, railY), Offset(qx + 6f, h * 0.23f), stroke)
    drawLine(wire, Offset(qx + 6f, h * 0.42f), Offset(qx + 6f, h * 0.57f), stroke)
    drawLine(wire, Offset(qx + 6f, h * 0.76f), Offset(qx + 6f, gndY), stroke)
    drawGround(qx + 6f, gndY)
    drawLine(wire, Offset(q1x + 6f, midY - 12f), Offset(qx - 15f, h * 0.33f), stroke)
    drawLine(wire, Offset(q1x + 6f, midY + 12f), Offset(qx - 15f, h * 0.67f), stroke)

    if (showLabels) {
        drawLabel(measurer, p.primaryTransistor, qx + 17f, h * 0.28f, PhosphorTeal, 7.4f)
        drawLabel(measurer, "Rf ${vals["Rf"] ?: "2.7k"}", w * 0.40f, h * 0.76f, CopperAmber, 7.2f)
    }

    // Feedback path Rf + Rfb
    drawResistorH(q1x + 10f, qx + 6f, h * 0.74f, CopperAmber.copy(alpha = 0.85f))

    // Output coupling cap Cout to Speaker
    drawNodeDot(qx + 6f, midY, CopperAmber)
    drawLine(wire, Offset(qx + 6f, midY), Offset(w * 0.74f - 5f, midY), stroke)
    drawCapH(w * 0.74f, midY, gap = 9f, plateH = 20f, color = PhaseBlue)
    if (showLabels) drawLabel(measurer, "Cout ${CircuitEngine.formatCapUf(p.outputCapUf)}", w * 0.67f, midY + 16f, PhaseBlue, 7.3f)
    drawLine(wire, Offset(w * 0.74f + 5f, midY), Offset(w * 0.85f, midY), stroke)
    drawSpeaker(w * 0.87f, midY, CopperAmber)
    drawLine(wire, Offset(w * 0.87f, midY + 15f), Offset(w * 0.87f, gndY), stroke)
    drawGround(w * 0.87f, gndY)
}

private fun DrawScope.drawOpAmp(
    measurer: TextMeasurer,
    p: CircuitParameters,
    vals: Map<String, String>,
    isClipping: Boolean,
    showLabels: Boolean
) {
    val w = size.width
    val h = size.height
    val wire = TextPrimary.copy(alpha = 0.78f)
    val stroke = 1.5.dp.toPx()
    val midY = h * 0.49f
    val triL = w * 0.40f
    val triR = w * 0.63f

    // Input coupling Cin + Ground Bias R1 (47k)
    drawLabel(measurer, "IN", w * 0.03f, midY - 14f, PhosphorTeal)
    drawLine(wire, Offset(w * 0.09f, midY - 10f), Offset(w * 0.19f - 3f, midY - 10f), stroke)
    drawCapH(w * 0.19f, midY - 10f, color = PhaseBlue)
    drawLine(wire, Offset(w * 0.19f + 3f, midY - 10f), Offset(triL, midY - 10f), stroke)
    val r1x = w * 0.28f
    drawNodeDot(r1x, midY - 10f, PhosphorTeal)
    drawResistorV(r1x, midY - 10f, h * 0.62f, wire)
    drawGround(r1x, h * 0.62f)
    if (showLabels) {
        drawLabel(measurer, "Cin ${CircuitEngine.formatCapUf(p.inputCapUf)}", w * 0.12f, midY - 29f, PhaseBlue, 7.2f)
        drawLabel(measurer, "R1 ${vals["R1"] ?: "47k"}", r1x - 42f, midY + 14f, CopperAmber, 7.2f)
    }

    // Op-Amp triangle
    val accent = if (isClipping) AlertCoral else PhosphorTeal
    val tri = Path().apply {
        moveTo(triL, midY - 32f)
        lineTo(triR, midY)
        lineTo(triL, midY + 32f)
        close()
    }
    drawPath(tri, accent.copy(alpha = 0.12f))
    drawPath(tri, accent, style = Stroke(stroke * 1.1f, join = StrokeJoin.Round))
    drawLabel(measurer, "+", triL + 6f, midY - 19f, PhosphorTeal)
    drawLabel(measurer, "-", triL + 6f, midY + 5f, TextMuted)
    drawLabel(measurer, p.primaryTransistor, triL - 6f, midY - 49f, accent, 8.5f)

    // Supply rails + decoupling bypass caps C+ / C-
    val tx = (triL + triR) / 2f
    drawLine(CopperAmber, Offset(tx, h * 0.13f), Offset(tx, midY - 18f), stroke)
    drawLabel(measurer, "+${p.supplyVoltage.toInt()}V", tx + 6f, h * 0.11f, CopperAmber)
    drawCapH(tx + 24f, h * 0.24f, gap = 5f, plateH = 10f, color = PhaseBlue)
    drawLine(wire, Offset(tx, h * 0.24f), Offset(tx + 21f, h * 0.24f), stroke * 0.8f)
    drawLabel(measurer, "C+", tx + 32f, h * 0.21f, PhaseBlue, 7f)

    drawLine(PhaseBlue, Offset(tx, midY + 18f), Offset(tx, h * 0.85f), stroke)
    drawLabel(measurer, "-${p.supplyVoltage.toInt()}V", tx + 6f, h * 0.82f, PhaseBlue)

    // Feedback Rf + Rg + HF Compensation Cap Cdom
    val fbY = h * 0.74f
    drawLine(wire, Offset(triL - 18f, midY + 13f), Offset(triL, midY + 13f), stroke)
    drawLine(wire, Offset(triL - 18f, midY + 13f), Offset(triL - 18f, fbY), stroke)
    drawResistorH(triL - 18f, triR + 18f, fbY, wire)
    // Cdom parallel to Rf
    drawLine(PhaseBlue, Offset(triL - 6f, fbY + 16f), Offset(triR + 6f, fbY + 16f), stroke * 0.8f)
    drawCapH(tx, fbY + 16f, gap = 5f, plateH = 10f, color = PhaseBlue)
    if (showLabels) {
        drawLabel(measurer, "Rf ${vals["Rf"] ?: ""}", tx - 22f, fbY - 16f, CopperAmber, 7.2f)
        drawLabel(measurer, "Cdom ${p.compCapPf.toInt()}pF", tx - 26f, fbY + 24f, PhaseBlue, 7f)
    }
    drawLine(wire, Offset(triR + 18f, fbY), Offset(triR + 18f, midY), stroke)
    drawResistorV(w * 0.34f, midY + 13f, h * 0.83f, wire)
    drawGround(w * 0.34f, h * 0.83f)
    if (showLabels) drawLabel(measurer, "Rg ${vals["Rg"] ?: "1k"}", w * 0.35f + 7f, h * 0.67f, CopperAmber, 7.1f)

    // Output Cbp & RL
    val cbpX = w * 0.75f
    drawLine(wire, Offset(triR, midY), Offset(cbpX - 4f, midY), stroke)
    drawCapH(cbpX, midY, color = PhaseBlue)
    if (showLabels) drawLabel(measurer, "Cbp", cbpX - 10f, midY + 14f, PhaseBlue, 7.2f)
    drawLine(wire, Offset(cbpX + 4f, midY), Offset(w * 0.87f, midY), stroke)
    drawResistorV(w * 0.87f, midY, h * 0.83f, CopperAmber)
    drawLabel(measurer, CircuitEngine.formatOhms(p.loadOhms), w * 0.81f, midY - 17f, CopperAmber)
    drawGround(w * 0.87f, h * 0.83f)
}

private fun DrawScope.drawDiffPair(
    measurer: TextMeasurer,
    p: CircuitParameters,
    vals: Map<String, String>,
    isClipping: Boolean,
    showLabels: Boolean
) {
    val w = size.width
    val h = size.height
    val wire = TextPrimary.copy(alpha = 0.78f)
    val stroke = 1.4.dp.toPx()
    val railPos = h * 0.14f
    val railNeg = h * 0.86f
    val midY = h * 0.45f
    val q1x = w * 0.35f
    val q2x = w * 0.65f

    drawLine(CopperAmber, Offset(w * 0.18f, railPos), Offset(w * 0.82f, railPos), stroke * 1.2f)
    drawLine(PhaseBlue, Offset(w * 0.24f, railNeg), Offset(w * 0.76f, railNeg), stroke * 1.2f)
    drawLabel(measurer, "+${p.supplyVoltage.toInt()}V", w * 0.03f, railPos - 6.dp.toPx(), CopperAmber, 8.8f)
    drawLabel(measurer, "-${p.supplyVoltage.toInt()}V", w * 0.03f, railNeg - 6.dp.toPx(), PhaseBlue, 8.8f)

    // Matched diff pair
    val accent = if (isClipping) AlertCoral else PhosphorTeal
    drawBjt(q1x, midY, r = 16f, isPnp = true, color = accent)
    drawBjt(q2x, midY, r = 16f, isPnp = true, color = accent)
    drawLabel(measurer, "Q1", q1x - 9f, midY - 29f, accent)
    drawLabel(measurer, "Q2", q2x - 9f, midY - 29f, accent)
    drawLabel(measurer, p.primaryTransistor, w * 0.42f, railPos + 6f, TextPrimary, 8.2f)

    // Collector loads Rc1 / Rc2
    drawNodeDot(q1x + 6f, railPos, CopperAmber)
    drawNodeDot(q2x + 6f, railPos, CopperAmber)
    drawResistorV(q1x + 6f, railPos, midY - 12f, wire)
    drawResistorV(q2x + 6f, railPos, midY - 12f, wire)
    if (showLabels) {
        drawLabel(measurer, "Rc1 ${vals["Rc1/2"] ?: ""}", q1x - 42f, h * 0.24f, CopperAmber, 7.2f)
        drawLabel(measurer, "Rc2", q2x + 15f, h * 0.24f, CopperAmber, 7.2f)
    }

    // Emitter Degeneration Re1 / Re2
    val tailY = h * 0.63f
    drawResistorV(q1x + 6f, midY + 12f, tailY, wire)
    drawResistorV(q2x + 6f, midY + 12f, tailY, wire)
    drawLine(wire, Offset(q1x + 6f, tailY), Offset(q2x + 6f, tailY), stroke)
    if (showLabels) {
        drawLabel(measurer, "Re1", q1x - 24f, h * 0.54f, TextMuted, 7.2f)
        drawLabel(measurer, "Re2", q2x + 15f, h * 0.54f, TextMuted, 7.2f)
    }

    // Tail Current Source & Zener Bias Reference
    val tailX = w * 0.50f
    drawNodeDot(tailX, tailY, CopperAmber)
    drawResistorV(tailX, tailY, railNeg, CopperAmber)
    drawDiodeV(tailX + 26f, h * 0.75f, PhaseBlue)
    drawLine(wire, Offset(tailX, tailY + 6f), Offset(tailX + 26f, tailY + 6f), stroke * 0.8f)
    drawLine(wire, Offset(tailX + 26f, tailY + 6f), Offset(tailX + 26f, h * 0.75f - 5f), stroke * 0.8f)
    drawLine(wire, Offset(tailX + 26f, h * 0.75f + 5f), Offset(tailX + 26f, railNeg), stroke * 0.8f)
    if (showLabels) {
        drawLabel(measurer, "Rtail ${vals["Rtail"] ?: ""}", tailX - 66f, h * 0.73f, CopperAmber, 7.1f)
        drawLabel(measurer, "Dz Bias", tailX + 35f, h * 0.73f, PhaseBlue, 7.1f)
    }

    // Input bias pull-downs Rin1 / Rin2
    val rin1X = w * 0.19f
    drawLine(wire, Offset(w * 0.09f, midY), Offset(q1x - 16f, midY), stroke)
    drawNodeDot(rin1X, midY, PhosphorTeal)
    drawResistorV(rin1X, midY, midY + 42f, wire)
    drawGround(rin1X, midY + 42f)
    drawLabel(measurer, "IN+", w * 0.02f, midY - 7f, PhosphorTeal)
    if (showLabels) drawLabel(measurer, "Rin1", rin1X - 28f, midY + 20f, TextMuted, 7.1f)

    val rin2X = w * 0.81f
    drawLine(wire, Offset(q2x + 16f, midY), Offset(w * 0.90f, midY), stroke)
    drawNodeDot(rin2X, midY, PhaseBlue)
    drawResistorV(rin2X, midY, midY + 42f, wire)
    drawGround(rin2X, midY + 42f)
    drawLabel(measurer, "FB-", w * 0.88f, midY - 7f, PhaseBlue)
    if (showLabels) drawLabel(measurer, "Rin2", rin2X + 8f, midY + 20f, TextMuted, 7.1f)
}
