package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.RailCompatibility
import com.example.data.model.TransistorPolarity
import com.example.data.model.TransistorRole
import com.example.data.model.TransistorSpec
import com.example.domain.CircuitEngine
import com.example.ui.components.SpecBadge
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.CopperAmber
import com.example.ui.theme.LabOutline
import com.example.ui.theme.LabSurface
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.OnPhosphorTeal
import com.example.ui.theme.PhaseBlue
import com.example.ui.theme.PhosphorTeal
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private enum class PartFilter(val label: String) {
    ALL("All"),
    NPN("NPN"),
    PNP("PNP"),
    LOW_NOISE("Low Noise"),
    DRIVER("Driver/VAS"),
    POWER("Power"),
    MOSFET("MOSFET"),
    OPAMP("Op-Amp")
}

@Composable
fun TransistorDbScreen(
    transistors: List<TransistorSpec>,
    reqVceo: Double,
    reqIcA: Double,
    reqPdW: Double,
    onSelectTransistor: (TransistorSpec) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(PartFilter.ALL) }
    var onlySafe by remember { mutableStateOf(false) }

    val filtered = remember(transistors, query, filter, onlySafe, reqVceo, reqIcA, reqPdW) {
        val q = query.trim().lowercase()
        transistors.filter { t ->
            val matchFilter = when (filter) {
                PartFilter.ALL -> true
                PartFilter.NPN -> t.polarity == TransistorPolarity.NPN
                PartFilter.PNP -> t.polarity == TransistorPolarity.PNP
                PartFilter.LOW_NOISE -> t.role == TransistorRole.LOW_NOISE
                PartFilter.DRIVER -> t.role == TransistorRole.DRIVER
                PartFilter.POWER -> t.role == TransistorRole.POWER
                PartFilter.MOSFET -> t.polarity == TransistorPolarity.NMOS || t.polarity == TransistorPolarity.PMOS
                PartFilter.OPAMP -> t.polarity == TransistorPolarity.OPAMP
            }
            val matchQuery = q.isEmpty() ||
                t.partNumber.lowercase().contains(q) ||
                t.packageType.lowercase().contains(q) ||
                t.aliases.lowercase().contains(q) ||
                t.notes.lowercase().contains(q) ||
                (t.complementaryPart?.lowercase()?.contains(q) == true)
            val matchSafe = !onlySafe ||
                CircuitEngine.checkCompatibility(t, reqVceo, reqIcA, reqPdW) != RailCompatibility.EXCEEDS_VOLTAGE &&
                CircuitEngine.checkCompatibility(t, reqVceo, reqIcA, reqPdW) != RailCompatibility.EXCEEDS_CURRENT &&
                CircuitEngine.checkCompatibility(t, reqVceo, reqIcA, reqPdW) != RailCompatibility.EXCEEDS_POWER
            matchFilter && matchQuery && matchSafe
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(R.string.transistor_search_hint), color = TextMuted) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = PhosphorTeal) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Outlined.Clear, contentDescription = "Clear search", tint = TextMuted)
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PhosphorTeal,
                unfocusedBorderColor = LabOutline,
                focusedContainerColor = LabSurface,
                unfocusedContainerColor = LabSurface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("transistor_search_input")
        )

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = onlySafe,
                onClick = { onlySafe = !onlySafe },
                label = { Text("≥${reqVceo.toInt()}V Safe", style = MonoMetricSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = SafeEmerald.copy(alpha = 0.2f),
                    selectedLabelColor = SafeEmerald,
                    labelColor = TextSecondary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = onlySafe,
                    borderColor = LabOutline,
                    selectedBorderColor = SafeEmerald
                ),
                modifier = Modifier.testTag("filter_safe_rails_chip")
            )
            PartFilter.entries.forEach { f ->
                val selected = filter == f
                FilterChip(
                    selected = selected,
                    onClick = { filter = f },
                    label = { Text(f.label, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PhosphorTeal,
                        selectedLabelColor = OnPhosphorTeal,
                        containerColor = LabSurface,
                        labelColor = TextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = LabOutline,
                        selectedBorderColor = PhosphorTeal
                    ),
                    modifier = Modifier.testTag("part_filter_${f.name.lowercase()}")
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = "${filtered.size} parts • Offline datasheet specs + live web PDF lookup",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Outlined.Memory, contentDescription = null, tint = TextMuted, modifier = Modifier.size(44.dp))
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.no_transistors_found), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.no_transistors_tip),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.partNumber }) { part ->
                    val compat = CircuitEngine.checkCompatibility(part, reqVceo, reqIcA, reqPdW)
                    TransistorRowCard(
                        part = part,
                        compat = compat,
                        onClick = { onSelectTransistor(part) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TransistorRowCard(
    part: TransistorSpec,
    compat: RailCompatibility,
    onClick: () -> Unit
) {
    val polarityColor = when (part.polarity) {
        TransistorPolarity.NPN, TransistorPolarity.NMOS -> PhosphorTeal
        TransistorPolarity.PNP, TransistorPolarity.PMOS -> PhaseBlue
        TransistorPolarity.OPAMP -> CopperAmber
    }
    val compatColor: Color = when (compat) {
        RailCompatibility.SAFE -> SafeEmerald
        RailCompatibility.MARGINAL -> CopperAmber
        else -> AlertCoral
    }
    val compatLabel = when (compat) {
        RailCompatibility.SAFE -> "SAFE"
        RailCompatibility.MARGINAL -> "MARGIN"
        RailCompatibility.EXCEEDS_VOLTAGE -> "LOW V"
        RailCompatibility.EXCEEDS_CURRENT -> "LOW A"
        RailCompatibility.EXCEEDS_POWER -> "LOW W"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(LabSurface)
            .border(1.dp, LabOutline, MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .padding(12.dp)
            .testTag("transistor_item_${part.partNumber}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = part.partNumber,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.width(8.dp))
                SpecBadge(text = part.polarity.label, color = polarityColor)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SpecBadge(text = part.packageType, color = TextSecondary)
                SpecBadge(text = compatLabel, color = compatColor)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Vceo ${part.vceoVolts.toInt()}V", style = MonoMetricSmall, color = CopperAmber)
            Text("Ic ${if (part.icMaxAmps < 1) "${(part.icMaxAmps * 1000).toInt()}mA" else "${part.icMaxAmps}A"}", style = MonoMetricSmall, color = TextPrimary)
            Text("Pd ${if (part.pdWatts < 1) "${(part.pdWatts * 1000).toInt()}mW" else "${part.pdWatts.toInt()}W"}", style = MonoMetricSmall, color = TextSecondary)
            Text("fT ${part.ftMhz.toInt()}MHz", style = MonoMetricSmall, color = PhaseBlue)
        }
        if (part.complementaryPart != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Pair: ${part.complementaryPart} • Pinout: ${part.pinout}",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}
