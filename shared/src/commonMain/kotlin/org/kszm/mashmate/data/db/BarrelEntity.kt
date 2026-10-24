package org.kszm.mashmate.data.db

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import org.kszm.mashmate.domain.Barrel
import kotlin.time.Instant

@Entity(
    tableName = "barrels",
    foreignKeys = [
        ForeignKey(
            entity = YearEntity::class,
            parentColumns = ["id"],
            childColumns = ["yearId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    // Also serves the foreign key lookups, since yearId is the first column.
    indices = [Index(value = ["yearId", "name"], unique = true)],
)
data class BarrelEntity(
    @PrimaryKey val id: String,
    val yearId: String,
    // NOCASE makes "Plum 1" and "plum 1" the same name (ASCII letters only, not accented ones).
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
    val note: String?,
    val fruitType: String?,
    val volumeLiters: Int?,
    val addedAt: Long,
    val createdAt: Long,
    val updatedAt: Long,
)

fun BarrelEntity.toDomain() = Barrel(
    id = id,
    yearId = yearId,
    name = name,
    note = note,
    fruitType = fruitType,
    volumeLiters = volumeLiters,
    addedAt = Instant.fromEpochMilliseconds(addedAt),
    createdAt = Instant.fromEpochMilliseconds(createdAt),
    updatedAt = Instant.fromEpochMilliseconds(updatedAt),
)

fun Barrel.toEntity() = BarrelEntity(
    id = id,
    yearId = yearId,
    name = name,
    note = note,
    fruitType = fruitType,
    volumeLiters = volumeLiters,
    addedAt = addedAt.toEpochMilliseconds(),
    createdAt = createdAt.toEpochMilliseconds(),
    updatedAt = updatedAt.toEpochMilliseconds(),
)
