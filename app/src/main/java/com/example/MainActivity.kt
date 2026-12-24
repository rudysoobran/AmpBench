package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.AmpBenchDatabase
import com.example.data.repository.AmpBenchRepository
import com.example.ui.components.EditPowerOutputDialog
import com.example.ui.components.EditVoltageDialog
import com.example.ui.screens.CalculatorsScreen
import com.example.ui.screens.ExpandedSchematicDialog
import com.example.ui.screens.SavedDesignsSheet
import com.example.ui.screens.TransistorDbScreen
import com.example.ui.screens.TransistorDetailSheet
import com.example.ui.screens.WorkbenchScreen
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.AmpBenchTheme
import com.example.ui.theme.CopperAmber
import com.example.ui.theme.LabBackground
import com.example.ui.theme.LabOutline
import com.example.ui.theme.LabSurface
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.OnPhosphorTeal
import com.example.ui.theme.PhosphorTeal
import com.example.ui.theme.SafeEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AmpBenchViewModel
import com.example.ui.viewmodel.AmpBenchViewModelFactory
import com.example.ui.viewmodel.AppTab

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#0E1216")),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#151B22"))
        )

        val db = AmpBenchDatabase.getInstance(applicationContext)
        val repository = AmpBenchRepository(db.transistorDao(), db.savedDesignDao())
        val factory = AmpBenchViewModelFactory(repository)

        setContent {
            AmpBenchTheme {
                val vm: AmpBenchViewModel = viewModel(factory = factory)
                AmpBenchRoot(viewModel = vm)
            }
        }
    }
}

@Composable
fun AmpBenchRoot(viewModel: AmpBenchViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    // Handle back navigation from secondary tabs back to Workbench
    if (state.activeTab != AppTab.WORKBENCH) {
        BackHandler {
            viewModel.selectTab(AppTab.WORKBENCH)
        }
    }

    Scaffold(
        containerColor = LabBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = LabSurface,
                    contentColor = PhosphorTeal,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        topBar = {
            AmpBenchHeader(
                isClipping = state.analysis.isClipping,
                supplyText = if (state.params.topology.isDualSupply) {
                    "±${state.params.supplyVoltage.toInt()}V"
                } else {
                    "+${state.params.supplyVoltage.toInt()}V"
                },
                onOpenSaved = { viewModel.setSavedSheetVisible(true) }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = LabSurface,
                tonalElevation = 0.dp
            ) {
                NavigationBarItem(
                    selected = state.activeTab == AppTab.WORKBENCH,
                    onClick = { viewModel.selectTab(AppTab.WORKBENCH) },
                    icon = {
                        Icon(
                            imageVector = if (state.activeTab == AppTab.WORKBENCH) Icons.Filled.GraphicEq else Icons.Outlined.GraphicEq,
                            contentDescription = stringResource(R.string.nav_workbench)
                        )
                    },
                    label = { Text(stringResource(R.string.nav_workbench), style = MonoMetricSmall) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = OnPhosphorTeal,
                        selectedTextColor = PhosphorTeal,
                        indicatorColor = PhosphorTeal,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    ),
                    modifier = Modifier.testTag("nav_workbench")
                )
                NavigationBarItem(
                    selected = state.activeTab == AppTab.CALCULATORS,
                    onClick = { viewModel.selectTab(AppTab.CALCULATORS) },
                    icon = {
                        Icon(
                            imageVector = if (state.activeTab == AppTab.CALCULATORS) Icons.Filled.Calculate else Icons.Outlined.Calculate,
                            contentDescription = stringResource(R.string.nav_calculators)
                        )
                    },
                    label = { Text(stringResource(R.string.nav_calculators), style = MonoMetricSmall) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = OnPhosphorTeal,
                        selectedTextColor = PhosphorTeal,
                        indicatorColor = PhosphorTeal,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    ),
                    modifier = Modifier.testTag("nav_calculators")
                )
                NavigationBarItem(
                    selected = state.activeTab == AppTab.TRANSISTORS,
                    onClick = { viewModel.selectTab(AppTab.TRANSISTORS) },
                    icon = {
                        Icon(
                            imageVector = if (state.activeTab == AppTab.TRANSISTORS) Icons.Filled.Memory else Icons.Outlined.Memory,
                            contentDescription = stringResource(R.string.nav_transistors)
                        )
                    },
                    label = { Text(stringResource(R.string.nav_transistors), style = MonoMetricSmall) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = OnPhosphorTeal,
                        selectedTextColor = PhosphorTeal,
                        indicatorColor = PhosphorTeal,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    ),
                    modifier = Modifier.testTag("nav_transistors")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Crossfade(targetState = state.activeTab, label = "tab_crossfade") { tab ->
                when (tab) {
                    AppTab.WORKBENCH -> WorkbenchScreen(
                        params = state.params,
                        analysis = state.analysis,
                        showPhase = state.showPhase,
                        savedCount = state.savedDesigns.size,
                        onSelectPreset = viewModel::selectPreset,
                        onUpdateParams = viewModel::updateParams,
                        onTogglePhase = viewModel::togglePhase,
                        onApplyRecommendedCaps = viewModel::applyRecommendedCaps,
                        onResetPreset = viewModel::resetPreset,
                        onSaveDesign = viewModel::saveDesign,
                        onOpenSavedDesigns = { viewModel.setSavedSheetVisible(true) },
                        onInspectTransistor = viewModel::openTransistorByPartNumber,
                        onEditVoltage = { viewModel.setEditVoltageDialogVisible(true) },
                        onEditPower = { viewModel.setEditPowerDialogVisible(true) },
                        onExpandSchematic = { viewModel.setExpandedSchematicVisible(true) }
                    )
                    AppTab.CALCULATORS -> CalculatorsScreen(
                        activeSupplyV = state.params.supplyVoltage,
                        activeLoadOhms = state.params.loadOhms,
                        activeDissipationW = state.analysis.dissipationWatts
                    )
                    AppTab.TRANSISTORS -> TransistorDbScreen(
                        transistors = state.transistors,
                        reqVceo = state.analysis.requiredVceo,
                        reqIcA = state.analysis.requiredIcAmps,
                        reqPdW = state.analysis.dissipationWatts,
                        onSelectTransistor = viewModel::selectTransistor
                    )
                }
            }
        }
    }

    if (state.showSavedSheet) {
        SavedDesignsSheet(
            designs = state.savedDesigns,
            onLoadDesign = viewModel::loadSavedDesign,
            onDeleteDesign = viewModel::deleteSavedDesign,
            onDismiss = { viewModel.setSavedSheetVisible(false) }
        )
    }

    if (state.showExpandedSchematic) {
        ExpandedSchematicDialog(
            params = state.params,
            analysis = state.analysis,
            onEditVoltage = { viewModel.setEditVoltageDialogVisible(true) },
            onEditPower = { viewModel.setEditPowerDialogVisible(true) },
            onDismiss = { viewModel.setExpandedSchematicVisible(false) }
        )
    }

    if (state.showEditVoltageDialog) {
        EditVoltageDialog(
            params = state.params,
            onApply = viewModel::applySupplyVoltage,
            onDismiss = { viewModel.setEditVoltageDialogVisible(false) }
        )
    }

    if (state.showEditPowerDialog) {
        EditPowerOutputDialog(
            params = state.params,
            currentWatts = state.analysis.outputRmsWatts,
            onApply = viewModel::applyTargetPowerOutput,
            onDismiss = { viewModel.setEditPowerDialogVisible(false) }
        )
    }

    state.selectedTransistor?.let { part ->
        TransistorDetailSheet(
            part = part,
            catalog = state.transistors,
            reqVceo = state.analysis.requiredVceo,
            reqIcA = state.analysis.requiredIcAmps,
            reqPdW = state.analysis.dissipationWatts,
            onSelectPart = { next -> viewModel.selectTransistor(next) },
            onUseInWorkbench = viewModel::useTransistorInWorkbench,
            onDismiss = { viewModel.selectTransistor(null) }
        )
    }
}

@Composable
private fun AmpBenchHeader(
    isClipping: Boolean,
    supplyText: String,
    onOpenSaved: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(LabSurface)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(PhosphorTeal.copy(alpha = 0.14f))
                    .border(1.dp, PhosphorTeal.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.GraphicEq,
                    contentDescription = null,
                    tint = PhosphorTeal,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = stringResource(R.string.workbench_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            val dotColor: Color = if (isClipping) AlertCoral else SafeEmerald
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(LabBackground)
                    .border(1.dp, LabOutline, RoundedCornerShape(20.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isClipping) "CLIP • $supplyText" else supplyText,
                    style = MonoMetricSmall,
                    color = if (isClipping) AlertCoral else CopperAmber
                )
            }
            IconButton(
                onClick = onOpenSaved,
                modifier = Modifier.testTag("header_saved_btn")
            ) {
                Icon(
                    imageVector = Icons.Outlined.BookmarkBorder,
                    contentDescription = stringResource(R.string.saved_designs),
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
