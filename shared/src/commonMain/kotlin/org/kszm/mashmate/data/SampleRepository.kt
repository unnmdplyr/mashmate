package org.kszm.mashmate.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.kszm.mashmate.data.db.SampleDao
import org.kszm.mashmate.data.db.toDomain
import org.kszm.mashmate.data.db.toEntity
import org.kszm.mashmate.domain.Sample

/** Storage of samples. Database constraint violations surface as `SQLiteException`. */
interface SampleRepository {
    /** The barrel's samples, oldest first. */
    fun observeByBarrel(barrelId: String): Flow<List<Sample>>
    /** Every sample of every barrel, oldest first. */
    suspend fun getAll(): List<Sample>
    suspend fun getById(id: String): Sample?
    suspend fun insert(sample: Sample)
    /** False if the sample did not exist. */
    suspend fun update(sample: Sample): Boolean
    /** False if the sample did not exist. */
    suspend fun delete(id: String): Boolean
}

class RoomSampleRepository(private val dao: SampleDao) : SampleRepository {
    override fun observeByBarrel(barrelId: String) = dao.observeByBarrel(barrelId).map { samples -> samples.map { it.toDomain() } }
    override suspend fun getAll() = dao.getAll().map { it.toDomain() }
    override suspend fun getById(id: String) = dao.getById(id)?.toDomain()
    override suspend fun insert(sample: Sample) = dao.insert(sample.toEntity())
    override suspend fun update(sample: Sample) = dao.update(sample.toEntity()) > 0
    override suspend fun delete(id: String) = dao.deleteById(id) > 0
}
