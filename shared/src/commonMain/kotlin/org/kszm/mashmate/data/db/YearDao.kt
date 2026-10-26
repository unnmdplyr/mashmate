package org.kszm.mashmate.data.db

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

// No update on purpose: a year can only be created and deleted.
@Dao
interface YearDao {

    /** Fails with an SQLite constraint error if the id or the year value already exists. */
    @Insert
    suspend fun insert(year: YearEntity)

    @Query("SELECT * FROM years ORDER BY value DESC")
    fun observeAll(): Flow<List<YearEntity>>

    @Query("SELECT * FROM years ORDER BY value")
    suspend fun getAll(): List<YearEntity>

    @Query("SELECT * FROM years WHERE id = :id")
    suspend fun getById(id: String): YearEntity?

    @Query("SELECT * FROM years WHERE value = :value")
    suspend fun getByValue(value: Int): YearEntity?

    /** Returns the number of deleted rows (0 or 1). */
    @Query("DELETE FROM years WHERE id = :id")
    suspend fun deleteById(id: String): Int
}
