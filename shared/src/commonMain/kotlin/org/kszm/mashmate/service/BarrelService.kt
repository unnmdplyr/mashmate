package org.kszm.mashmate.service

import kotlinx.coroutines.flow.Flow
import org.kszm.mashmate.data.BarrelRepository
import org.kszm.mashmate.data.YearRepository
import org.kszm.mashmate.domain.Barrel
import org.kszm.mashmate.domain.BarrelClosedException
import org.kszm.mashmate.domain.DuplicateBarrelNameException
import org.kszm.mashmate.domain.EntityKind
import org.kszm.mashmate.domain.NotFoundException
import org.kszm.mashmate.domain.ValidationException
import org.kszm.mashmate.domain.throwIfAny
import kotlin.time.Clock
import kotlin.time.Instant

/** What the user enters for a barrel. Text is trimmed; empty optional text is stored as null. */
data class BarrelInput(
    val name: String,
    val note: String? = null,
    val fruitType: String? = null,
    val volumeLiters: Int? = null,
    val addedAt: Instant,
)

interface BarrelService {
    /** The year's barrels in the order they were added. */
    fun observeBarrels(yearId: String): Flow<List<Barrel>>

    suspend fun getBarrel(id: String): Barrel?

    /** The barrel and its later changes; null once it is deleted (or if it never existed). */
    fun observeBarrel(id: String): Flow<Barrel?>

    /**
     * @throws NotFoundException if the year does not exist
     * @throws ValidationException if a field breaks a rule
     * @throws DuplicateBarrelNameException if the year already has a barrel with this name (ignoring case)
     */
    suspend fun createBarrel(yearId: String, input: BarrelInput): Barrel

    /**
     * Same checks as [createBarrel]; the barrel stays in its year.
     * @throws BarrelClosedException if the barrel is closed
     */
    suspend fun updateBarrel(id: String, input: BarrelInput): Barrel

    /**
     * Closes the barrel: it and its samples become read only until [reopenBarrel]. Closing a closed barrel again
     * changes its date and note. The date is not checked against the samples. The note is trimmed; empty is null.
     * @throws NotFoundException if there is no such barrel
     * @throws ValidationException if the note is too long
     */
    suspend fun closeBarrel(id: String, closedAt: Instant, note: String?): Barrel

    /**
     * Makes a closed barrel editable again. Its closing date and note are kept for the next [closeBarrel].
     * @throws NotFoundException if there is no such barrel
     */
    suspend fun reopenBarrel(id: String): Barrel

    /**
     * Deletes the barrel with all its samples, closed or not.
     * @throws NotFoundException if there is no such barrel
     */
    suspend fun deleteBarrel(id: String)
}

class DefaultBarrelService(
    private val years: YearRepository,
    private val barrels: BarrelRepository,
    private val transactions: TransactionRunner,
    private val clock: Clock,
    private val ids: IdGenerator,
) : BarrelService {

    override fun observeBarrels(yearId: String) = barrels.observeByYear(yearId)

    override suspend fun getBarrel(id: String) = barrels.getById(id)

    override fun observeBarrel(id: String) = barrels.observeById(id)

    override suspend fun createBarrel(yearId: String, input: BarrelInput): Barrel {
        val now = clock.now()
        val clean = input.normalized()
        val barrel = Barrel(
            id = ids.newId(),
            yearId = yearId,
            name = clean.name,
            note = clean.note,
            fruitType = clean.fruitType,
            volumeLiters = clean.volumeLiters,
            addedAt = clean.addedAt,
            createdAt = now,
            updatedAt = now,
        )
        barrel.validate().throwIfAny()
        transactions.write {
            years.getById(yearId) ?: throw NotFoundException(EntityKind.YEAR, yearId)
            requireUniqueName(barrel)
            barrels.insert(barrel)
        }
        return barrel
    }

    override suspend fun updateBarrel(id: String, input: BarrelInput): Barrel = transactions.write {
        val existing = barrels.getById(id) ?: throw NotFoundException(EntityKind.BARREL, id)
        if (existing.closed) throw BarrelClosedException(id)
        val clean = input.normalized()
        val barrel = existing.copy(
            name = clean.name,
            note = clean.note,
            fruitType = clean.fruitType,
            volumeLiters = clean.volumeLiters,
            addedAt = clean.addedAt,
            updatedAt = clock.now(),
        )
        barrel.validate().throwIfAny()
        requireUniqueName(barrel)
        barrels.update(barrel)
        barrel
    }

    override suspend fun closeBarrel(id: String, closedAt: Instant, note: String?): Barrel = transactions.write {
        val existing = barrels.getById(id) ?: throw NotFoundException(EntityKind.BARREL, id)
        val barrel = existing.copy(closed = true, closedAt = closedAt, closedNote = note.trimToNull(), updatedAt = clock.now())
        barrel.validate().throwIfAny()
        barrels.update(barrel)
        barrel
    }

    override suspend fun reopenBarrel(id: String): Barrel = transactions.write {
        val existing = barrels.getById(id) ?: throw NotFoundException(EntityKind.BARREL, id)
        if (!existing.closed) return@write existing
        val barrel = existing.copy(closed = false, updatedAt = clock.now())
        barrels.update(barrel)
        barrel
    }

    override suspend fun deleteBarrel(id: String) {
        if (!barrels.delete(id)) throw NotFoundException(EntityKind.BARREL, id)
    }

    // Checked here as well as by the database, because the database ignores case only for A-Z,
    // while equals(ignoreCase) also matches accented letters (Körte = KÖRTE).
    private suspend fun requireUniqueName(barrel: Barrel) {
        val clash = barrels.getByYear(barrel.yearId)
            .any { it.id != barrel.id && it.name.equals(barrel.name, ignoreCase = true) }
        if (clash) throw DuplicateBarrelNameException(barrel.yearId, barrel.name)
    }

    private fun BarrelInput.normalized() = copy(
        name = name.trim(),
        note = note.trimToNull(),
        fruitType = fruitType.trimToNull(),
    )
}
