package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.TransistorPolarity
import com.example.data.model.TransistorRole
import com.example.data.model.TransistorSpec

@Entity(tableName = "transistors")
data class TransistorEntity(
    @PrimaryKey val partNumber: String,
    val manufacturer: String,
    val polarity: String,
    val role: String,
    val packageType: String,
    val pinout: String,
    val vceoVolts: Double,
    val vcboVolts: Double,
    val icMaxAmps: Double,
    val pdWatts: Double,
    val hfeMin: Int,
    val hfeMax: Int,
    val ftMhz: Double,
    val vbeVolts: Double,
    val cobPf: Double,
    val tjMaxC: Int,
    val complementaryPart: String?,
    val notes: String,
    val datasheetUrl: String,
    val aliases: String
)

fun TransistorEntity.toDomain(): TransistorSpec = TransistorSpec(
    partNumber = partNumber,
    manufacturer = manufacturer,
    polarity = TransistorPolarity.valueOf(polarity),
    role = TransistorRole.valueOf(role),
    packageType = packageType,
    pinout = pinout,
    vceoVolts = vceoVolts,
    vcboVolts = vcboVolts,
    icMaxAmps = icMaxAmps,
    pdWatts = pdWatts,
    hfeMin = hfeMin,
    hfeMax = hfeMax,
    ftMhz = ftMhz,
    vbeVolts = vbeVolts,
    cobPf = cobPf,
    tjMaxC = tjMaxC,
    complementaryPart = complementaryPart,
    notes = notes,
    datasheetUrl = datasheetUrl,
    aliases = aliases
)

fun TransistorSpec.toEntity(): TransistorEntity = TransistorEntity(
    partNumber = partNumber,
    manufacturer = manufacturer,
    polarity = polarity.name,
    role = role.name,
    packageType = packageType,
    pinout = pinout,
    vceoVolts = vceoVolts,
    vcboVolts = vcboVolts,
    icMaxAmps = icMaxAmps,
    pdWatts = pdWatts,
    hfeMin = hfeMin,
    hfeMax = hfeMax,
    ftMhz = ftMhz,
    vbeVolts = vbeVolts,
    cobPf = cobPf,
    tjMaxC = tjMaxC,
    complementaryPart = complementaryPart,
    notes = notes,
    datasheetUrl = datasheetUrl,
    aliases = aliases
)
