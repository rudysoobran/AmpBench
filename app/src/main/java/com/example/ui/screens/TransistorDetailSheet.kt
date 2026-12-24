package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.RailCompatibility
import com.example.data.model.SubstitutionCandidate
import com.example.data.model.TransistorSpec
import com.example.domain.CircuitEngine
import com.example.ui.components.PinoutDiagram
import com.example.ui.components.SpecBadge
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.CopperAmber
import com.example.ui.theme.LabBackground
import com.example.ui.theme.LabOutline
import com.example.ui.theme.LabSurface
import com.example.ui.theme.MonoMetricMedium
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.OnPhosphorTeal
import com.example.ui.theme.PhaseBlue
import com.example.ui.theme.PhosphorTeal
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransistorDetailSheet(
    part: TransistorSpec,
    catalog: List<TransistorSpec>,
    reqVceo: Double,
    reqIcA: Double,
    reqPdW: Double,
    onSelectPart: (TransistorSpec) -> Unit,
    onUseInWorkbench: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val substitutes = remember(part, catalog) { CircuitEngine.findSubstitutions(part, catalog) }
    val compat = remember(part, reqVceo, reqIcA, reqPdW) {
        CircuitEngine.checkCompatibility(part, reqVceo, reqIcA, reqPdW)
    }
    val compPart = remember(part, catalog) {
        part.complementaryPart?.let { name -> catalog.firstOrNull { it.partNumber.equals(name, true) } }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LabSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(part.partNumber, style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text("${part.manufacturer} • ${part.role.label}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                SpecBadge(text = part.polarity.label, color = PhosphorTeal)
            }

            // Active Workbench Compatibility Pill
            val (compatColor, compatText) = when (compat) {
                RailCompatibility.SAFE -> SafeEmerald to "Safe for active circuit (Req ${reqVceo.toInt()}V / ${String.format(java.util.Locale.US, "%.2f", reqIcA)}A)"
                RailCompatibility.MARGINAL -> CopperAmber to "Marginal headroom on active circuit — verify heatsink"
                RailCompatibility.EXCEEDS_VOLTAGE -> AlertCoral to "Unsafe: active circuit needs ≥${reqVceo.toInt()}V Vceo"
                RailCompatibility.EXCEEDS_CURRENT -> AlertCoral to "Unsafe: active circuit needs ≥${String.format(java.util.Locale.US, "%.2f", reqIcA)}A Ic"
                RailCompatibility.EXCEEDS_POWER -> AlertCoral to "Unsafe: active circuit dissipates ~${String.format(java.util.Locale.US, "%.1f", reqPdW)}W"
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(compatColor.copy(alpha = 0.13f))
                    .border(1.dp, compatColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Text(compatText, style = MaterialTheme.typography.bodySmall, color = compatColor)
            }

            // Front-View Drawn Pinout Diagram
            PinoutDiagram(
                packageType = part.packageType,
                pinout = part.pinout,
                partNumber = part.partNumber
            )

            // Datasheet Specifications Grid
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(LabBackground)
                    .border(1.dp, LabOutline, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("ELECTRICAL SPECIFICATIONS", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SpecCell("Vceo Max", "${part.vceoVolts.toInt()} V", CopperAmber, Modifier.weight(1f))
                    SpecCell("Vcbo Max", "${part.vcboVolts.toInt()} V", CopperAmber, Modifier.weight(1f))
                    SpecCell("Ic Max", if (part.icMaxAmps < 1) "${(part.icMaxAmps * 1000).toInt()} mA" else "${part.icMaxAmps} A", PhosphorTeal, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SpecCell("Pd Max", if (part.pdWatts < 1) "${(part.pdWatts * 1000).toInt()} mW" else "${part.pdWatts} W", PhaseBlue, Modifier.weight(1f))
                    SpecCell("hFE / AOL", "${part.hfeMin}–${part.hfeMax}", PhosphorTeal, Modifier.weight(1f))
                    SpecCell("fT / GBW", "${part.ftMhz} MHz", PhaseBlue, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SpecCell("Vbe / Vgs", "${part.vbeVolts} V", TextPrimary, Modifier.weight(1f))
                    SpecCell("Cob", "${part.cobPf} pF", TextPrimary, Modifier.weight(1f))
                    SpecCell("Tj Max", "${part.tjMaxC} °C", TextPrimary, Modifier.weight(1f))
                }
            }

            Text(part.notes, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

            // Action Buttons: Apply to Workbench + Open Official Datasheet PDF + Copy Part
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        onUseInWorkbench(part.partNumber)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PhosphorTeal, contentColor = OnPhosphorTeal),
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("use_transistor_workbench_btn")
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Use in Amp", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = { openDatasheetUrl(context, part.datasheetUrl) },
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("open_datasheet_pdf_btn")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.open_datasheet), style = MaterialTheme.typography.labelMedium)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val searchUrl = "https://www.alldatasheet.com/view.jsp?Searchword=${Uri.encode(part.partNumber)}"
                        openDatasheetUrl(context, searchUrl)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.search_datasheet), style = MonoMetricSmall, color = PhaseBlue)
                }
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Part Number", part.partNumber))
                        Toast.makeText(context, "Copied ${part.partNumber}", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.copy_part), style = MonoMetricSmall)
                }
            }

            // Complementary Pair Jump
            if (compPart != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(PhaseBlue.copy(alpha = 0.1f))
                        .border(1.dp, PhaseBlue.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .clickable { onSelectPart(compPart) }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("COMPLEMENTARY PAIR", style = MaterialTheme.typography.labelSmall, color = PhaseBlue)
                        Text("${compPart.partNumber} (${compPart.polarity.label} • ${compPart.packageType})", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    }
                    Icon(Icons.Outlined.SwapHoriz, contentDescription = "Open complementary pair", tint = PhaseBlue)
                }
            }

            // Compatible Substitutes Section
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("COMPATIBLE SUBSTITUTIONS (${substitutes.size})", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                if (substitutes.isEmpty()) {
                    Text(
                        "No higher-rated same-polarity substitutes in local catalog. Use Web Lookup to check external cross-references.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                } else {
                    substitutes.forEach { sub ->
                        SubstitutionRow(sub = sub, onClick = { onSelectPart(sub.candidate) })
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecCell(label: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(value, style = MonoMetricMedium, color = color, maxLines = 1)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubstitutionRow(sub: SubstitutionCandidate, onClick: () -> Unit) {
    val c = sub.candidate
    val scoreColor = when {
        sub.score >= 82 -> SafeEmerald
        sub.score >= 68 -> CopperAmber
        else -> PhaseBlue
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(LabBackground)
            .border(1.dp, LabOutline, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(10.dp)
            .testTag("substitute_${c.partNumber}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${c.partNumber}  •  ${c.packageType}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                val vDelta = String.format(java.util.Locale.US, "%+.0fV", sub.deltaVceo)
                val iDelta = if (kotlin.math.abs(sub.deltaIc) < 1) {
                    String.format(java.util.Locale.US, "%+.0fmA", sub.deltaIc * 1000.0)
                } else {
                    String.format(java.util.Locale.US, "%+.1fA", sub.deltaIc)
                }
                Text("Δ Vceo $vDelta  •  Δ Ic $iDelta  •  Pin: ${c.pinout}", style = MonoMetricSmall, color = TextSecondary)
            }
            SpecBadge(text = "${sub.score}% MATCH", color = scoreColor)
        }
        if (sub.badges.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                sub.badges.forEach { badge ->
                    val bCol = when {
                        badge.contains("Check") -> CopperAmber
                        badge.contains("Drop-in") || badge.contains("Known") -> SafeEmerald
                        else -> PhaseBlue
                    }
                    SpecBadge(text = badge, color = bCol)
                }
            }
        }
    }
}

private fun openDatasheetUrl(context: Context, url: String) {
    if (!url.startsWith("https://")) return
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, context.getString(R.string.error_no_browser), Toast.LENGTH_SHORT).show()
    }
}
