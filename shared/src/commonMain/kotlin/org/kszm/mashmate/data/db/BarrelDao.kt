package org.kszm.mashmate.data.db

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BarrelDao {

    /** Fails with an SQLite constraint error on a duplicate id, a name already used in the year, or an unknown year. */
    @Insert
    suspend fun insert(barrel: BarrelEntity)

    /** Returns the number of updated rows (0 or 1). Fails like [insert] on a duplicate name or unknown year. */
    @Update
    suspend fun update(barrel: BarrelEntity): Int

    @Query("SELECT * FROM barrels WHERE yearId = :yearId ORDER BY addedAt, name")
    fun observeByYear(yearId: String): Flow<List<BarrelEntity>>

    @Query("SELECT * FROM barrels WHERE yearId = :yearId ORDER BY addedAt, name")
    suspend fun getByYear(yearId: String): List<BarrelEntity>

    @Query("SELECT * FROM barrels ORDER BY addedAt, name, id")
    suspend fun getAll(): List<BarrelEntity>

    @Query("SELECT * FROM barrels WHERE id = :id")
    suspend fun getById(id: String): BarrelEntity?

    @Query("SELECT * FROM barrels WHERE id = :id")
    fun observeById(id: String): Flow<BarrelEntity?>

    /** Returns the number of deleted rows (0 or 1). The barrel's samples are deleted with it. */
    @Query("DELETE FROM barrels WHERE id = :id")
    suspend fun deleteById(id: String): Int
}
