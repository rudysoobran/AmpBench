package com.example.data.repository

import com.example.data.local.SavedDesignDao
import com.example.data.local.SavedDesignEntity
import com.example.data.local.TransistorDao
import com.example.data.local.TransistorSeedData
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.model.CircuitParameters
import com.example.data.model.SavedDesignSummary
import com.example.data.model.TransistorSpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AmpBenchRepository(
    private val transistorDao: TransistorDao,
    private val savedDesignDao: SavedDesignDao
) {
    val transistors: Flow<List<TransistorSpec>> =
        transistorDao.getAllTransistors().map { list -> list.map { it.toDomain() } }

    val savedDesigns: Flow<List<SavedDesignSummary>> =
        savedDesignDao.getAllDesigns().map { list -> list.map { it.toDomain() } }

    suspend fun ensureSeeded() {
        if (transistorDao.count() < TransistorSeedData.all.size) {
            transistorDao.insertAll(TransistorSeedData.all.map { it.toEntity() })
        }
    }

    suspend fun saveDesign(customName: String, params: CircuitParameters): Long {
        val entity = SavedDesignEntity(
            customName = customName.trim().ifEmpty { params.name },
            presetId = params.id,
            topology = params.topology.name,
            supplyVoltage = params.supplyVoltage,
            loadOhms = params.loadOhms,
            inputMvRms = params.inputMvRms,
            targetGainDb = params.targetGainDb,
            inputCapUf = params.inputCapUf,
            outputCapUf = params.outputCapUf,
            compCapPf = params.compCapPf,
            quiescentMa = params.quiescentMa,
            primaryTransistor = params.primaryTransistor
        )
        return savedDesignDao.insertDesign(entity)
    }

    suspend fun deleteDesign(id: Long) {
        savedDesignDao.deleteById(id)
    }
}
