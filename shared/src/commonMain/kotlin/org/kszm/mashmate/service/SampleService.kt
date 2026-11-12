package org.kszm.mashmate.service

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.kszm.mashmate.data.BarrelRepository
import org.kszm.mashmate.data.SampleRepository
import org.kszm.mashmate.domain.AbvEstimator
import org.kszm.mashmate.domain.BarrelClosedException
import org.kszm.mashmate.domain.EntityKind
import org.kszm.mashmate.domain.NotFoundException
import org.kszm.mashmate.domain.Sample
import org.kszm.mashmate.domain.ValidationException
import org.kszm.mashmate.domain.throwIfAny
import kotlin.time.Clock
import kotlin.time.Instant

/** What the user enters for a sample. The note is trimmed; an empty note is stored as null. */
data class SampleInput(
    val takenAt: Instant,
    val temperatureC: Double? = null,
    val ph: Double? = null,
    val brix: Double? = null,
    val note: String? = null,
)

/** A sample with its estimated ABV, calculated on read and never stored. Null without a Brix value. */
data class SampleWithAbv(val sample: Sample, val estimatedAbv: Double?)

interface SampleService {
    /** The barrel's samples, oldest first, each with its ABV estimate. */
    fun observeSamples(barrelId: String): Flow<List<SampleWithAbv>>

    suspend fun getSample(id: String): Sample?

    /**
     * @throws NotFoundException if the barrel does not exist
     * @throws ValidationException if a value is out of range, the note is too long, or nothing is filled in
     * @throws BarrelClosedException if the barrel is closed
     */
    suspend fun createSample(barrelId: String, input: SampleInput): Sample

    /** Same checks as [createSample]; the sample stays in its barrel. */
    suspend fun updateSample(id: String, input: SampleInput): Sample

    /**
     * @throws NotFoundException if there is no such sample
     * @throws BarrelClosedException if its barrel is closed
     */
    suspend fun deleteSample(id: String)
}

class DefaultSampleService(
    private val barrels: BarrelRepository,
    private val samples: SampleRepository,
    private val transactions: TransactionRunner,
    private val clock: Clock,
    private val ids: IdGenerator,
) : SampleService {

    override fun observeSamples(barrelId: String) = samples.observeByBarrel(barrelId).map { list ->
        val originalBrix = AbvEstimator.originalBrix(list)
        list.map { sample ->
            val abv = if (originalBrix != null && sample.brix != null) {
                AbvEstimator.estimate(originalBrix, sample.brix)
            } else {
                null
            }
            SampleWithAbv(sample, abv)
        }
    }

    override suspend fun getSample(id: String) = samples.getById(id)

    override suspend fun createSample(barrelId: String, input: SampleInput): Sample {
        val now = clock.now()
        val clean = input.normalized()
        val sample = Sample(
            id = ids.newId(),
            barrelId = barrelId,
            takenAt = clean.takenAt,
            temperatureC = clean.temperatureC,
            ph = clean.ph,
            brix = clean.brix,
            note = clean.note,
            createdAt = now,
            updatedAt = now,
        )
        sample.validate().throwIfAny()
        transactions.write {
            requireOpen(barrelId)
            samples.insert(sample)
        }
        return sample
    }

    override suspend fun updateSample(id: String, input: SampleInput): Sample = transactions.write {
        val existing = samples.getById(id) ?: throw NotFoundException(EntityKind.SAMPLE, id)
        requireOpen(existing.barrelId)
        val clean = input.normalized()
        val sample = existing.copy(
            takenAt = clean.takenAt,
            temperatureC = clean.temperatureC,
            ph = clean.ph,
            brix = clean.brix,
            note = clean.note,
            updatedAt = clock.now(),
        )
        sample.validate().throwIfAny()
        samples.update(sample)
        sample
    }

    override suspend fun deleteSample(id: String) = transactions.write {
        val existing = samples.getById(id) ?: throw NotFoundException(EntityKind.SAMPLE, id)
        requireOpen(existing.barrelId)
        samples.delete(id)
        Unit
    }

    /** The barrel must exist and be open for its samples to change. */
    private suspend fun requireOpen(barrelId: String) {
        val barrel = barrels.getById(barrelId) ?: throw NotFoundException(EntityKind.BARREL, barrelId)
        if (barrel.closed) throw BarrelClosedException(barrelId)
    }

    private fun SampleInput.normalized() = copy(note = note.trimToNull())
}
