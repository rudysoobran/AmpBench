package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CopperAmber
import com.example.ui.theme.LabBackground
import com.example.ui.theme.LabOutline
import com.example.ui.theme.LabSurfaceElevated
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.PhaseBlue
import com.example.ui.theme.PhosphorTeal
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@Composable
fun PinoutDiagram(
    packageType: String,
    pinout: String,
    partNumber: String,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val pins = pinout.split("-").map { it.trim() }.filter { it.isNotEmpty() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(LabBackground)
            .border(1.dp, LabOutline, RoundedCornerShape(14.dp))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "FRONT VIEW PINOUT",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            SpecBadge(text = packageType, color = CopperAmber)
        }

        Spacer(Modifier.height(6.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(106.dp)
        ) {
            val cx = size.width / 2f
            val bodyW = when {
                packageType.contains("TO-264") || packageType.contains("TO-3P") || packageType.contains("TO-247") -> 118.dp.toPx()
                packageType.contains("TO-220") || packageType.contains("TO-126") -> 96.dp.toPx()
                packageType == "TO-3" -> 126.dp.toPx()
                packageType.contains("DIP") -> 136.dp.toPx()
                else -> 88.dp.toPx()
            }
            val bodyH = 44.dp.toPx()
            val topY = 12.dp.toPx()

            if (packageType == "TO-3") {
                // Classic oval metal TO-3 can
                drawOval(
                    color = LabSurfaceElevated,
                    topLeft = Offset(cx - bodyW / 2f, topY),
                    size = Size(bodyW, 52.dp.toPx())
                )
                drawOval(
                    color = LabOutline,
                    topLeft = Offset(cx - bodyW / 2f, topY),
                    size = Size(bodyW, 52.dp.toPx()),
                    style = Stroke(2.dp.toPx())
                )
                // Mounting holes
                drawCircle(LabBackground, 5.dp.toPx(), Offset(cx - bodyW * 0.36f, topY + 26.dp.toPx()))
                drawCircle(LabBackground, 5.dp.toPx(), Offset(cx + bodyW * 0.36f, topY + 26.dp.toPx()))
                // Base & Emitter pins
                drawCircle(CopperAmber, 6.dp.toPx(), Offset(cx - 18.dp.toPx(), topY + 22.dp.toPx()))
                drawCircle(PhosphorTeal, 6.dp.toPx(), Offset(cx + 18.dp.toPx(), topY + 32.dp.toPx()))
                val lB = textMeasurer.measure("1:B", MonoMetricSmall.copy(fontSize = 10.sp, color = CopperAmber))
                val lE = textMeasurer.measure("2:E", MonoMetricSmall.copy(fontSize = 10.sp, color = PhosphorTeal))
                val lC = textMeasurer.measure("CASE: Collector", MonoMetricSmall.copy(fontSize = 10.sp, color = PhaseBlue))
                drawText(lB, topLeft = Offset(cx - 56.dp.toPx(), topY + 60.dp.toPx()))
                drawText(lE, topLeft = Offset(cx + 22.dp.toPx(), topY + 60.dp.toPx()))
                drawText(lC, topLeft = Offset(cx - lC.size.width / 2f, topY + 78.dp.toPx()))
            } else if (packageType.contains("DIP")) {
                // 8-pin audio op-amp package
                drawRoundRect(
                    color = LabSurfaceElevated,
                    topLeft = Offset(cx - bodyW / 2f, topY + 12.dp.toPx()),
                    size = Size(bodyW, 42.dp.toPx()),
                    cornerRadius = CornerRadius(6.dp.toPx())
                )
                drawRoundRect(
                    color = LabOutline,
                    topLeft = Offset(cx - bodyW / 2f, topY + 12.dp.toPx()),
                    size = Size(bodyW, 42.dp.toPx()),
                    cornerRadius = CornerRadius(6.dp.toPx()),
                    style = Stroke(1.5.dp.toPx())
                )
                // Notch
                drawCircle(LabBackground, 5.dp.toPx(), Offset(cx - bodyW / 2f, topY + 33.dp.toPx()))
                val topLabels = listOf("8:+V", "7:OUT", "6:IN-", "5:IN+")
                val botLabels = listOf("1:OUT", "2:IN-", "3:IN+", "4:-V")
                for (i in 0..3) {
                    val px = cx - bodyW * 0.36f + i * (bodyW * 0.24f)
                    drawLine(CopperAmber, Offset(px, topY + 4.dp.toPx()), Offset(px, topY + 12.dp.toPx()), 3.dp.toPx(), StrokeCap.Round)
                    drawLine(PhosphorTeal, Offset(px, topY + 54.dp.toPx()), Offset(px, topY + 62.dp.toPx()), 3.dp.toPx(), StrokeCap.Round)
                    val tl = textMeasurer.measure(topLabels[i], MonoMetricSmall.copy(fontSize = 8.sp, color = TextPrimary))
                    val bl = textMeasurer.measure(botLabels[i], MonoMetricSmall.copy(fontSize = 8.sp, color = TextPrimary))
                    drawText(tl, topLeft = Offset(px - tl.size.width / 2f, topY - 10.dp.toPx()))
                    drawText(bl, topLeft = Offset(px - bl.size.width / 2f, topY + 66.dp.toPx()))
                }
                val partLayout = textMeasurer.measure(partNumber, MonoMetricSmall.copy(fontSize = 11.sp, color = PhosphorTeal))
                drawText(partLayout, topLeft = Offset(cx - partLayout.size.width / 2f, topY + 26.dp.toPx()))
            } else {
                // Standard 3-pin TO-92 / TO-126 / TO-220 / TO-247 / TO-3P / TO-264
                if (packageType.contains("TO-220") || packageType.contains("TO-126") || packageType.contains("TO-3P") || packageType.contains("TO-247") || packageType.contains("TO-264")) {
                    // Metal/mounting tab at top
                    drawRoundRect(
                        color = LabOutline.copy(alpha = 0.6f),
                        topLeft = Offset(cx - bodyW * 0.38f, topY - 8.dp.toPx()),
                        size = Size(bodyW * 0.76f, 16.dp.toPx()),
                        cornerRadius = CornerRadius(4.dp.toPx())
                    )
                    drawCircle(LabBackground, 4.5.dp.toPx(), Offset(cx, topY))
                }
                drawRoundRect(
                    color = LabSurfaceElevated,
                    topLeft = Offset(cx - bodyW / 2f, topY + 4.dp.toPx()),
                    size = Size(bodyW, bodyH),
                    cornerRadius = CornerRadius(if (packageType == "TO-92") 14.dp.toPx() else 6.dp.toPx())
                )
                drawRoundRect(
                    color = PhosphorTeal.copy(alpha = 0.55f),
                    topLeft = Offset(cx - bodyW / 2f, topY + 4.dp.toPx()),
                    size = Size(bodyW, bodyH),
                    cornerRadius = CornerRadius(if (packageType == "TO-92") 14.dp.toPx() else 6.dp.toPx()),
                    style = Stroke(1.5.dp.toPx())
                )
                val partLayout = textMeasurer.measure(partNumber, MonoMetricSmall.copy(fontSize = 11.sp, color = TextPrimary))
                drawText(partLayout, topLeft = Offset(cx - partLayout.size.width / 2f, topY + 18.dp.toPx()))

                val legColors = listOf(CopperAmber, PhosphorTeal, PhaseBlue)
                val count = pins.size.coerceAtLeast(3)
                val spacing = bodyW * 0.30f
                val startX = cx - spacing * (count - 1) / 2f
                pins.take(3).forEachIndexed { idx, label ->
                    val lx = startX + idx * spacing
                    val col = legColors[idx % legColors.size]
                    drawLine(
                        color = col,
                        start = Offset(lx, topY + 4.dp.toPx() + bodyH),
                        end = Offset(lx, topY + bodyH + 26.dp.toPx()),
                        strokeWidth = 3.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    val txt = "${idx + 1}: $label"
                    val meas = textMeasurer.measure(txt, MonoMetricSmall.copy(fontSize = 10.sp, color = col))
                    drawText(meas, topLeft = Offset(lx - meas.size.width / 2f, topY + bodyH + 31.dp.toPx()))
                }
            }
        }
    }
}
