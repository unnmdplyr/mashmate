package org.kszm.mashmate.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.kszm.mashmate.data.db.YearDao
import org.kszm.mashmate.data.db.toDomain
import org.kszm.mashmate.data.db.toEntity
import org.kszm.mashmate.domain.Year

/** Storage of years. Database constraint violations surface as `SQLiteException`. */
interface YearRepository {
    /** All years, newest first. */
    fun observeAll(): Flow<List<Year>>
    /** Every year, oldest first. */
    suspend fun getAll(): List<Year>
    suspend fun getById(id: String): Year?
    suspend fun getByValue(value: Int): Year?
    suspend fun insert(year: Year)
    /** Deletes the year with its barrels and samples; false if it did not exist. */
    suspend fun delete(id: String): Boolean
}

class RoomYearRepository(private val dao: YearDao) : YearRepository {
    override fun observeAll() = dao.observeAll().map { years -> years.map { it.toDomain() } }
    override suspend fun getAll() = dao.getAll().map { it.toDomain() }
    override suspend fun getById(id: String) = dao.getById(id)?.toDomain()
    override suspend fun getByValue(value: Int) = dao.getByValue(value)?.toDomain()
    override suspend fun insert(year: Year) = dao.insert(year.toEntity())
    override suspend fun delete(id: String) = dao.deleteById(id) > 0
}
