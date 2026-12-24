package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CircuitPresets
import com.example.data.local.toCircuitParameters
import com.example.data.model.CircuitAnalysisResult
import com.example.data.model.CircuitParameters
import com.example.data.model.SavedDesignSummary
import com.example.data.model.TransistorSpec
import com.example.data.repository.AmpBenchRepository
import com.example.domain.CircuitEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab {
    WORKBENCH,
    CALCULATORS,
    TRANSISTORS
}

data class AmpBenchUiState(
    val activeTab: AppTab = AppTab.WORKBENCH,
    val params: CircuitParameters = CircuitPresets.all.first(),
    val analysis: CircuitAnalysisResult = CircuitEngine.analyze(CircuitPresets.all.first()),
    val showPhase: Boolean = true,
    val transistors: List<TransistorSpec> = emptyList(),
    val savedDesigns: List<SavedDesignSummary> = emptyList(),
    val selectedTransistor: TransistorSpec? = null,
    val showSavedSheet: Boolean = false,
    val showExpandedSchematic: Boolean = false,
    val showEditVoltageDialog: Boolean = false,
    val showEditPowerDialog: Boolean = false,
    val toastMessage: String? = null
)

class AmpBenchViewModel(
    private val repository: AmpBenchRepository
) : ViewModel() {

    private val _activeTab = MutableStateFlow(AppTab.WORKBENCH)
    private val _params = MutableStateFlow(CircuitPresets.all[1]) // Start on iconic Class-AB Push-Pull!
    private val _showPhase = MutableStateFlow(true)
    private val _selectedTransistor = MutableStateFlow<TransistorSpec?>(null)
    private val _showSavedSheet = MutableStateFlow(false)
    private val _showExpandedSchematic = MutableStateFlow(false)
    private val _showEditVoltageDialog = MutableStateFlow(false)
    private val _showEditPowerDialog = MutableStateFlow(false)
    private val _toastMessage = MutableStateFlow<String?>(null)

    private val _transistors = repository.transistors.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _savedDesigns = repository.savedDesigns.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val uiState: StateFlow<AmpBenchUiState> = combine(
        combine(_activeTab, _params, _showPhase, _transistors, _savedDesigns) { tab, p, phase, parts, saved ->
            val activePart = parts.firstOrNull { it.partNumber.equals(p.primaryTransistor, true) }
            val result = CircuitEngine.analyze(p, activePart)
            Tuple5(tab, p, phase, parts, saved) to result
        },
        combine(
            _selectedTransistor,
            _showSavedSheet,
            _showExpandedSchematic,
            _showEditVoltageDialog,
            _showEditPowerDialog
        ) { sel, savedSheet, expanded, editV, editP ->
            Tuple5(sel, savedSheet, expanded, editV, editP)
        },
        _toastMessage
    ) { (core, analysis), ui, toast ->
        AmpBenchUiState(
            activeTab = core.a,
            params = core.b,
            analysis = analysis,
            showPhase = core.c,
            transistors = core.d,
            savedDesigns = core.e,
            selectedTransistor = ui.a,
            showSavedSheet = ui.b,
            showExpandedSchematic = ui.c,
            showEditVoltageDialog = ui.d,
            showEditPowerDialog = ui.e,
            toastMessage = toast
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AmpBenchUiState(
            params = CircuitPresets.all[1],
            analysis = CircuitEngine.analyze(CircuitPresets.all[1])
        )
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun selectPreset(preset: CircuitParameters) {
        _params.value = preset
    }

    fun updateParams(transform: (CircuitParameters) -> CircuitParameters) {
        _params.update(transform)
    }

    fun applySupplyVoltage(volts: Double) {
        _params.update { cur ->
            val clamped = volts.coerceIn(cur.minSupplyVoltage, cur.maxSupplyVoltage)
            cur.copy(supplyVoltage = clamped)
        }
        val railPrefix = if (_params.value.topology.isDualSupply) "±" else "+"
        _toastMessage.value = "Supply rail set to $railPrefix${String.format(java.util.Locale.US, "%.1f", _params.value.supplyVoltage)} V"
    }

    fun applyTargetPowerOutput(targetWatts: Double, autoSizeRail: Boolean) {
        _params.update { cur ->
            val av = Math.pow(10.0, cur.targetGainDb / 20.0)
            val vrmsNeeded = Math.sqrt(targetWatts * cur.loadOhms.coerceAtLeast(2.0))
            val vinMv = ((vrmsNeeded / av) * 1000.0).coerceIn(10.0, 2500.0)
            val neededVpk = vrmsNeeded * Math.sqrt(2.0)
            val newSupply = if (autoSizeRail) {
                val rail = if (cur.topology.isDualSupply) neededVpk + 3.8 else (neededVpk + 3.2) * 2.0
                rail.coerceIn(cur.minSupplyVoltage, cur.maxSupplyVoltage)
            } else {
                cur.supplyVoltage
            }
            cur.copy(
                inputMvRms = vinMv,
                supplyVoltage = newSupply
            )
        }
        val label = if (targetWatts < 1.0) "${(targetWatts * 1000).toInt()} mW" else "${String.format(java.util.Locale.US, "%.1f", targetWatts)} W"
        _toastMessage.value = "Target output set to $label RMS"
    }

    fun togglePhase() {
        _showPhase.update { !it }
    }

    fun resetPreset() {
        val base = CircuitPresets.byId(_params.value.id)
        _params.value = base
        _toastMessage.value = "Reset to ${base.topology.shortName} defaults"
    }

    fun applyRecommendedCaps() {
        val recs = uiState.value.analysis.recommendations
        val cinRec = recs.firstOrNull { it.designator == "Cin" && it.suggestedValue != null }?.suggestedValue
        val coutRec = recs.firstOrNull { (it.designator == "Cout" || it.designator == "Cfb" || it.designator == "Cbp") && it.suggestedValue != null }?.suggestedValue
        _params.update { cur ->
            cur.copy(
                inputCapUf = cinRec ?: cur.inputCapUf,
                outputCapUf = coutRec ?: cur.outputCapUf
            )
        }
        _toastMessage.value = "Applied standard capacitor values for 20 Hz bass"
    }

    fun saveDesign(name: String) {
        viewModelScope.launch {
            repository.saveDesign(name, _params.value)
            _toastMessage.value = "Saved \"$name\""
        }
    }

    fun loadSavedDesign(summary: SavedDesignSummary) {
        val base = CircuitPresets.byId(summary.presetId)
        _params.value = summary.toCircuitParameters(base)
        _activeTab.value = AppTab.WORKBENCH
        _toastMessage.value = "Loaded \"${summary.customName}\""
    }

    fun deleteSavedDesign(id: Long) {
        viewModelScope.launch {
            repository.deleteDesign(id)
            _toastMessage.value = "Design removed"
        }
    }

    fun openTransistorByPartNumber(partNumber: String) {
        val match = _transistors.value.firstOrNull { it.partNumber.equals(partNumber, true) }
        if (match != null) {
            _selectedTransistor.value = match
        } else {
            _activeTab.value = AppTab.TRANSISTORS
        }
    }

    fun selectTransistor(part: TransistorSpec?) {
        _selectedTransistor.value = part
    }

    fun useTransistorInWorkbench(partNumber: String) {
        _params.update { it.copy(primaryTransistor = partNumber) }
        _activeTab.value = AppTab.WORKBENCH
        _toastMessage.value = "Active transistor set to $partNumber"
    }

    fun setSavedSheetVisible(visible: Boolean) {
        _showSavedSheet.value = visible
    }

    fun setExpandedSchematicVisible(visible: Boolean) {
        _showExpandedSchematic.value = visible
    }

    fun setEditVoltageDialogVisible(visible: Boolean) {
        _showEditVoltageDialog.value = visible
    }

    fun setEditPowerDialogVisible(visible: Boolean) {
        _showEditPowerDialog.value = visible
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    private data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
}
