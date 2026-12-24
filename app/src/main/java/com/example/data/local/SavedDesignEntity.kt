package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.CircuitParameters
import com.example.data.model.CircuitTopology
import com.example.data.model.SavedDesignSummary

@Entity(tableName = "saved_designs")
data class SavedDesignEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customName: String,
    val presetId: String,
    val topology: String,
    val supplyVoltage: Double,
    val loadOhms: Double,
    val inputMvRms: Double,
    val targetGainDb: Double,
    val inputCapUf: Double,
    val outputCapUf: Double,
    val compCapPf: Double,
    val quiescentMa: Double,
    val primaryTransistor: String,
    val savedAtMillis: Long = System.currentTimeMillis()
)

fun SavedDesignEntity.toDomain(): SavedDesignSummary = SavedDesignSummary(
    id = id,
    customName = customName,
    presetId = presetId,
    topology = CircuitTopology.valueOf(topology),
    supplyVoltage = supplyVoltage,
    loadOhms = loadOhms,
    inputMvRms = inputMvRms,
    targetGainDb = targetGainDb,
    inputCapUf = inputCapUf,
    outputCapUf = outputCapUf,
    compCapPf = compCapPf,
    quiescentMa = quiescentMa,
    primaryTransistor = primaryTransistor,
    savedAtMillis = savedAtMillis
)

fun SavedDesignSummary.toCircuitParameters(basePreset: CircuitParameters): CircuitParameters =
    basePreset.copy(
        name = customName,
        supplyVoltage = supplyVoltage,
        loadOhms = loadOhms,
        inputMvRms = inputMvRms,
        targetGainDb = targetGainDb,
        inputCapUf = inputCapUf,
        outputCapUf = outputCapUf,
        compCapPf = compCapPf,
        quiescentMa = quiescentMa,
        primaryTransistor = primaryTransistor
    )
