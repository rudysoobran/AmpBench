package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.FrequencyPoint
import com.example.domain.CircuitEngine
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.CopperAmber
import com.example.ui.theme.LabBackground
import com.example.ui.theme.LabOutline
import com.example.ui.theme.LabOutlineSubtle
import com.example.ui.theme.LabSurface
import com.example.ui.theme.LabSurfaceElevated
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.PhaseBlue
import com.example.ui.theme.PhosphorTeal
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottom
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberEnd
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStart
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.marker.rememberDefaultCartesianMarker
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoZoomState
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.component.rememberShapeComponent
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import com.patrykandpatrick.vico.compose.common.fill
import com.patrykandpatrick.vico.compose.common.shader.verticalGradient
import com.patrykandpatrick.vico.core.cartesian.Zoom
import com.patrykandpatrick.vico.core.cartesian.axis.Axis
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.core.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.core.cartesian.data.lineSeries
import com.patrykandpatrick.vico.core.cartesian.decoration.HorizontalLine
import com.patrykandpatrick.vico.core.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.core.cartesian.marker.DefaultCartesianMarker
import com.patrykandpatrick.vico.core.cartesian.marker.LineCartesianLayerMarkerTarget
import com.patrykandpatrick.vico.core.common.Insets
import com.patrykandpatrick.vico.core.common.shader.ShaderProvider
import com.patrykandpatrick.vico.core.common.shape.CorneredShape
import com.patrykandpatrick.vico.core.common.shape.DashedShape
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

@Composable
fun FrequencyResponseChart(
    points: List<FrequencyPoint>,
    midbandGainDb: Double,
    lowCutoffHz: Double,
    highCutoffHz: Double,
    isClipping: Boolean = false,
    showPhase: Boolean,
    onTogglePhase: () -> Unit,
    modifier: Modifier = Modifier
) {
    val modelProducer = remember { CartesianChartModelProducer() }

    val minDb = (midbandGainDb - 24.0).toInt().toDouble()
    val maxDb = (midbandGainDb + 6.0).toInt().toDouble()
    val minus3Db = midbandGainDb - 3.0

    // Push updated frequency & phase series into Vico whenever circuit parameters change
    LaunchedEffect(points, showPhase) {
        if (points.size < 2) return@LaunchedEffect
        val logFreqs = points.map { log10(it.frequencyHz.coerceAtLeast(10.0)) }
        val gainValues = points.map { it.gainDb }
        val phaseValues = points.map { it.phaseDeg }
        modelProducer.runTransaction {
            lineSeries {
                series(x = logFreqs, y = gainValues)
            }
            if (showPhase) {
                lineSeries {
                    series(x = logFreqs, y = phaseValues)
                }
            }
        }
    }

    val freqFormatter = remember {
        CartesianValueFormatter { _, value, _ ->
            val hz = 10.0.pow(value)
            when {
                hz >= 1000.0 -> {
                    val k = hz / 1000.0
                    if (k >= 10.0) "${k.toInt()}k" else String.format(Locale.US, "%.1fk", k).removeSuffix(".0k") + if (String.format(Locale.US, "%.1f", k).endsWith(".0")) "k" else ""
                }
                else -> "${hz.toInt()}"
            }
        }
    }

    val gainFormatter = remember {
        CartesianValueFormatter { _, value, _ ->
            "${value.toInt()}dB"
        }
    }

    val phaseFormatter = remember {
        CartesianValueFormatter { _, value, _ ->
            "${value.toInt()}°"
        }
    }

    val markerValueFormatter = remember(showPhase) {
        DefaultCartesianMarker.ValueFormatter { _, targets ->
            val lineTargets = targets.filterIsInstance<LineCartesianLayerMarkerTarget>()
            val first = lineTargets.firstOrNull()?.points?.firstOrNull()?.entry ?: return@ValueFormatter ""
            val hz = 10.0.pow(first.x)
            val freqStr = CircuitEngine.formatFreq(hz)
            val gainStr = String.format(Locale.US, "%.1f dB", first.y)
            val phaseTarget = lineTargets.getOrNull(1)?.points?.firstOrNull()?.entry
            if (showPhase && phaseTarget != null) {
                "$freqStr  •  $gainStr  •  ${String.format(Locale.US, "%+.0f°", phaseTarget.y)}"
            } else {
                "$freqStr  •  $gainStr"
            }
        }
    }

    val markerLabel = rememberTextComponent(
        color = TextPrimary,
        textSize = 11.sp,
        padding = Insets(horizontalDp = 8f, verticalDp = 4f),
        background = rememberShapeComponent(
            fill = fill(LabSurfaceElevated),
            strokeFill = fill(PhosphorTeal.copy(alpha = 0.7f)),
            strokeThickness = 1.dp,
            shape = CorneredShape.rounded(allPercent = 25)
        )
    )
    val markerGuideline = rememberLineComponent(
        fill = fill(CopperAmber.copy(alpha = 0.8f)),
        thickness = 1.2.dp,
        shape = DashedShape(dashLengthDp = 5f, gapLengthDp = 4f)
    )
    val markerIndicator = rememberShapeComponent(
        fill = fill(CopperAmber),
        strokeFill = fill(LabBackground),
        strokeThickness = 2.dp,
        shape = CorneredShape.Pill
    )
    val marker = rememberDefaultCartesianMarker(
        label = markerLabel,
        valueFormatter = markerValueFormatter,
        indicator = { markerIndicator },
        indicatorSize = 10.dp,
        guideline = markerGuideline
    )

    val gainColor = if (isClipping) AlertCoral else PhosphorTeal
    val gainLayer = rememberLineCartesianLayer(
        lineProvider = LineCartesianLayer.LineProvider.series(
            LineCartesianLayer.rememberLine(
                fill = LineCartesianLayer.LineFill.single(fill(gainColor)),
                areaFill = LineCartesianLayer.AreaFill.single(
                    fill(
                        ShaderProvider.verticalGradient(
                            arrayOf(
                                gainColor.copy(alpha = 0.28f),
                                Color.Transparent
                            )
                        )
                    )
                ),
                stroke = LineCartesianLayer.LineStroke.Continuous(thicknessDp = 2.4f)
            )
        ),
        rangeProvider = remember(minDb, maxDb) {
            CartesianLayerRangeProvider.fixed(minX = 1.0, maxX = 5.0, minY = minDb, maxY = maxDb)
        },
        verticalAxisPosition = Axis.Position.Vertical.Start
    )

    val phaseLayer = rememberLineCartesianLayer(
        lineProvider = LineCartesianLayer.LineProvider.series(
            LineCartesianLayer.rememberLine(
                fill = LineCartesianLayer.LineFill.single(fill(PhaseBlue.copy(alpha = 0.88f))),
                stroke = LineCartesianLayer.LineStroke.Dashed(thicknessDp = 1.6f, dashLengthDp = 6f, gapLengthDp = 4f)
            )
        ),
        rangeProvider = remember {
            CartesianLayerRangeProvider.fixed(minX = 1.0, maxX = 5.0, minY = -90.0, maxY = 180.0)
        },
        verticalAxisPosition = Axis.Position.Vertical.End
    )

    val minus3DbLine = HorizontalLine(
        y = { minus3Db },
        line = rememberLineComponent(
            fill = fill(CopperAmber.copy(alpha = 0.72f)),
            thickness = 1.1.dp,
            shape = DashedShape(dashLengthDp = 6f, gapLengthDp = 5f)
        ),
        label = { "-3 dB" },
        labelComponent = rememberTextComponent(
            color = CopperAmber,
            textSize = 9.sp,
            padding = Insets(horizontalDp = 4f, verticalDp = 1f),
            background = rememberShapeComponent(
                fill = fill(LabBackground.copy(alpha = 0.85f)),
                shape = CorneredShape.rounded(allPercent = 25)
            )
        )
    )

    val axisLabelSmall = rememberTextComponent(color = TextMuted, textSize = 9.sp)
    val phaseAxisLabel = rememberTextComponent(color = PhaseBlue, textSize = 9.sp)
    val axisLine = rememberLineComponent(fill = fill(LabOutline), thickness = 1.dp)
    val gridLine = rememberLineComponent(fill = fill(LabOutlineSubtle), thickness = 0.7.dp)

    val chart = if (showPhase) {
        rememberCartesianChart(
            gainLayer,
            phaseLayer,
            startAxis = VerticalAxis.rememberStart(
                label = axisLabelSmall,
                line = axisLine,
                guideline = gridLine,
                valueFormatter = gainFormatter,
                itemPlacer = remember { VerticalAxis.ItemPlacer.count(count = { 6 }) }
            ),
            endAxis = VerticalAxis.rememberEnd(
                label = phaseAxisLabel,
                line = axisLine,
                guideline = null,
                valueFormatter = phaseFormatter,
                itemPlacer = remember { VerticalAxis.ItemPlacer.count(count = { 4 }) }
            ),
            bottomAxis = HorizontalAxis.rememberBottom(
                label = axisLabelSmall,
                line = axisLine,
                guideline = gridLine,
                valueFormatter = freqFormatter,
                itemPlacer = remember { HorizontalAxis.ItemPlacer.aligned(spacing = { 1 }) }
            ),
            marker = marker,
            decorations = listOf(minus3DbLine)
        )
    } else {
        rememberCartesianChart(
            gainLayer,
            startAxis = VerticalAxis.rememberStart(
                label = axisLabelSmall,
                line = axisLine,
                guideline = gridLine,
                valueFormatter = gainFormatter,
                itemPlacer = remember { VerticalAxis.ItemPlacer.count(count = { 6 }) }
            ),
            bottomAxis = HorizontalAxis.rememberBottom(
                label = axisLabelSmall,
                line = axisLine,
                guideline = gridLine,
                valueFormatter = freqFormatter,
                itemPlacer = remember { HorizontalAxis.ItemPlacer.aligned(spacing = { 1 }) }
            ),
            marker = marker,
            decorations = listOf(minus3DbLine)
        )
    }

    val scrollState = rememberVicoScrollState(scrollEnabled = true)
    val zoomState = rememberVicoZoomState(zoomEnabled = true, initialZoom = Zoom.Content)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(LabSurface)
            .border(1.dp, if (isClipping) AlertCoral.copy(alpha = 0.55f) else LabOutline, MaterialTheme.shapes.large)
            .padding(14.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.freq_response_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    SpecBadge(
                        text = if (isClipping) "CLIPPING" else "BODE",
                        color = if (isClipping) AlertCoral else PhosphorTeal
                    )
                }
                Text(
                    text = "BW (-3 dB): ${CircuitEngine.formatFreq(lowCutoffHz)} – ${CircuitEngine.formatFreq(highCutoffHz)} • Mid ${String.format(Locale.US, "%.1f", midbandGainDb)} dB",
                    style = MonoMetricSmall,
                    color = if (isClipping) AlertCoral else PhosphorTeal
                )
            }
            FilterChip(
                selected = showPhase,
                onClick = onTogglePhase,
                label = {
                    Text(
                        text = stringResource(R.string.phase_overlay),
                        style = MonoMetricSmall
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = PhaseBlue.copy(alpha = 0.2f),
                    selectedLabelColor = PhaseBlue,
                    labelColor = TextSecondary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = showPhase,
                    borderColor = LabOutline,
                    selectedBorderColor = PhaseBlue
                ),
                modifier = Modifier.testTag("toggle_phase_chip")
            )
        }

        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(228.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(LabBackground)
                .border(1.dp, LabOutlineSubtle, RoundedCornerShape(12.dp))
                .padding(horizontal = 6.dp, vertical = 8.dp)
                .testTag("frequency_response_chart")
        ) {
            CartesianChartHost(
                chart = chart,
                modelProducer = modelProducer,
                scrollState = scrollState,
                zoomState = zoomState,
                modifier = Modifier.fillMaxWidth().height(212.dp)
            )
        }

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = gainColor, label = "Gain (dB)")
            LegendDot(color = CopperAmber, label = "-3 dB Threshold")
            LegendDot(color = PhaseBlue, label = "Phase (°)")
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = "Touch & drag to inspect • Pinch to zoom across 10 Hz – 100 kHz",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(10.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
    }
}
