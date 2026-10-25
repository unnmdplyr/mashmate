package org.kszm.mashmate.service

import kotlinx.coroutines.flow.Flow
import org.kszm.mashmate.data.YearRepository
import org.kszm.mashmate.domain.DuplicateYearException
import org.kszm.mashmate.domain.EntityKind
import org.kszm.mashmate.domain.NotFoundException
import org.kszm.mashmate.domain.ValidationException
import org.kszm.mashmate.domain.Year
import org.kszm.mashmate.domain.throwIfAny
import kotlin.time.Clock

/** Years: create, read and delete. A year cannot be changed. */
interface YearService {
    /** All years, newest first. */
    fun observeYears(): Flow<List<Year>>

    suspend fun getYear(id: String): Year?

    /**
     * Any year from 1970 to 2100 is accepted here; limiting the UI to the current year is the UI's job.
     * @throws ValidationException for a year outside the range
     * @throws DuplicateYearException if the year already exists
     */
    suspend fun createYear(value: Int): Year

    /**
     * Deletes the year with all its barrels and samples.
     * @throws NotFoundException if there is no such year
     */
    suspend fun deleteYear(id: String)
}

class DefaultYearService(
    private val years: YearRepository,
    private val transactions: TransactionRunner,
    private val clock: Clock,
    private val ids: IdGenerator,
) : YearService {

    override fun observeYears() = years.observeAll()

    override suspend fun getYear(id: String) = years.getById(id)

    override suspend fun createYear(value: Int): Year {
        val now = clock.now()
        val year = Year(id = ids.newId(), value = value, createdAt = now, updatedAt = now)
        year.validate().throwIfAny()
        transactions.write {
            if (years.getByValue(value) != null) throw DuplicateYearException(value)
            years.insert(year)
        }
        return year
    }

    override suspend fun deleteYear(id: String) {
        if (!years.delete(id)) throw NotFoundException(EntityKind.YEAR, id)
    }
}
