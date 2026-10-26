package org.kszm.mashmate.data.db

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SampleDao {

    /** Fails with an SQLite constraint error on a duplicate id or an unknown barrel. */
    @Insert
    suspend fun insert(sample: SampleEntity)

    /** Returns the number of updated rows (0 or 1). Fails like [insert] on an unknown barrel. */
    @Update
    suspend fun update(sample: SampleEntity): Int

    /** Oldest first, the order the chart and the ABV estimate need. */
    @Query("SELECT * FROM samples WHERE barrelId = :barrelId ORDER BY takenAt, createdAt")
    fun observeByBarrel(barrelId: String): Flow<List<SampleEntity>>

    @Query("SELECT * FROM samples ORDER BY takenAt, createdAt, id")
    suspend fun getAll(): List<SampleEntity>

    @Query("SELECT * FROM samples WHERE id = :id")
    suspend fun getById(id: String): SampleEntity?

    /** Returns the number of deleted rows (0 or 1). */
    @Query("DELETE FROM samples WHERE id = :id")
    suspend fun deleteById(id: String): Int
}
