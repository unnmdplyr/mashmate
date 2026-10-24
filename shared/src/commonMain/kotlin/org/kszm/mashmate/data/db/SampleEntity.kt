package org.kszm.mashmate.data.db

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import org.kszm.mashmate.domain.Sample
import kotlin.time.Instant

@Entity(
    tableName = "samples",
    foreignKeys = [
        ForeignKey(
            entity = BarrelEntity::class,
            parentColumns = ["id"],
            childColumns = ["barrelId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    // Also serves the foreign key lookups, since barrelId is the first column.
    indices = [Index(value = ["barrelId", "takenAt"])],
)
data class SampleEntity(
    @PrimaryKey val id: String,
    val barrelId: String,
    val takenAt: Long,
    val temperatureC: Double?,
    val ph: Double?,
    val brix: Double?,
    val note: String?,
    val createdAt: Long,
    val updatedAt: Long,
)

fun SampleEntity.toDomain() = Sample(
    id = id,
    barrelId = barrelId,
    takenAt = Instant.fromEpochMilliseconds(takenAt),
    temperatureC = temperatureC,
    ph = ph,
    brix = brix,
    note = note,
    createdAt = Instant.fromEpochMilliseconds(createdAt),
    updatedAt = Instant.fromEpochMilliseconds(updatedAt),
)

fun Sample.toEntity() = SampleEntity(
    id = id,
    barrelId = barrelId,
    takenAt = takenAt.toEpochMilliseconds(),
    temperatureC = temperatureC,
    ph = ph,
    brix = brix,
    note = note,
    createdAt = createdAt.toEpochMilliseconds(),
    updatedAt = updatedAt.toEpochMilliseconds(),
)
