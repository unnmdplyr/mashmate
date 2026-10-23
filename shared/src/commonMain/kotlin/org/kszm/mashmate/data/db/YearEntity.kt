package org.kszm.mashmate.data.db

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import org.kszm.mashmate.domain.Year
import kotlin.time.Instant

@Entity(tableName = "years", indices = [Index(value = ["value"], unique = true)])
data class YearEntity(
    @PrimaryKey val id: String,
    val value: Int,
    val createdAt: Long,
    val updatedAt: Long,
)

fun YearEntity.toDomain() = Year(
    id = id,
    value = value,
    createdAt = Instant.fromEpochMilliseconds(createdAt),
    updatedAt = Instant.fromEpochMilliseconds(updatedAt),
)

fun Year.toEntity() = YearEntity(
    id = id,
    value = value,
    createdAt = createdAt.toEpochMilliseconds(),
    updatedAt = updatedAt.toEpochMilliseconds(),
)
