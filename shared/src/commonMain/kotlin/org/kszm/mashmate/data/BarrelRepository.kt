package org.kszm.mashmate.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.kszm.mashmate.data.db.BarrelDao
import org.kszm.mashmate.data.db.toDomain
import org.kszm.mashmate.data.db.toEntity
import org.kszm.mashmate.domain.Barrel

/** Storage of barrels. Database constraint violations surface as `SQLiteException`. */
interface BarrelRepository {
    /** The year's barrels in the order they were added. */
    fun observeByYear(yearId: String): Flow<List<Barrel>>
    /** The year's barrels as a one-off read, usable inside a transaction. */
    suspend fun getByYear(yearId: String): List<Barrel>
    /** Every barrel of every year, in the order added. */
    suspend fun getAll(): List<Barrel>
    suspend fun getById(id: String): Barrel?
    fun observeById(id: String): Flow<Barrel?>
    suspend fun insert(barrel: Barrel)
    /** False if the barrel did not exist. */
    suspend fun update(barrel: Barrel): Boolean
    /** Deletes the barrel with its samples; false if it did not exist. */
    suspend fun delete(id: String): Boolean
}

class RoomBarrelRepository(private val dao: BarrelDao) : BarrelRepository {
    override fun observeByYear(yearId: String) = dao.observeByYear(yearId).map { barrels -> barrels.map { it.toDomain() } }
    override suspend fun getByYear(yearId: String) = dao.getByYear(yearId).map { it.toDomain() }
    override suspend fun getAll() = dao.getAll().map { it.toDomain() }
    override suspend fun getById(id: String) = dao.getById(id)?.toDomain()
    override fun observeById(id: String) = dao.observeById(id).map { it?.toDomain() }
    override suspend fun insert(barrel: Barrel) = dao.insert(barrel.toEntity())
    override suspend fun update(barrel: Barrel) = dao.update(barrel.toEntity()) > 0
    override suspend fun delete(id: String) = dao.deleteById(id) > 0
}
