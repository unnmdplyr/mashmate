package org.kszm.mashmate.service

import androidx.room3.Room
import org.kszm.mashmate.data.RoomBarrelRepository
import org.kszm.mashmate.data.RoomSampleRepository
import org.kszm.mashmate.data.RoomTransactionRunner
import org.kszm.mashmate.data.RoomYearRepository
import org.kszm.mashmate.data.db.MashMateDatabase
import org.kszm.mashmate.data.db.buildMashMateDatabase
import org.kszm.mashmate.transfer.CsvExporter
import org.kszm.mashmate.transfer.CsvImporter
import org.kszm.mashmate.transfer.XlsxExporter
import org.kszm.mashmate.transfer.XlsxImporter
import kotlin.time.Clock
import kotlin.time.Instant

/** A clock the test moves by hand. */
class TestClock(var now: Instant) : Clock {
    override fun now() = now
}

/** Ids "id1", "id2", … in creation order. */
class SequentialIds : IdGenerator {
    private var counter = 0
    override fun newId() = "id${++counter}"
}

/** All three services on a fresh in-memory database. Close it after the test. */
class ServiceFixture(transactionsFor: (MashMateDatabase) -> TransactionRunner = ::RoomTransactionRunner) {
    val clock = TestClock(Instant.parse("2026-09-28T08:00:00Z"))
    val database = Room.inMemoryDatabaseBuilder<MashMateDatabase>().buildMashMateDatabase()

    private val ids = SequentialIds()
    private val yearRepository = RoomYearRepository(database.yearDao())
    private val barrelRepository = RoomBarrelRepository(database.barrelDao())
    private val sampleRepository = RoomSampleRepository(database.sampleDao())
    private val transactions = transactionsFor(database)

    val years: YearService = DefaultYearService(yearRepository, transactions, clock, ids)
    val barrels: BarrelService = DefaultBarrelService(yearRepository, barrelRepository, transactions, clock, ids)
    val samples: SampleService = DefaultSampleService(barrelRepository, sampleRepository, transactions, clock, ids)
    val csvExporter = CsvExporter(yearRepository, barrelRepository, sampleRepository, transactions)
    val csvImporter = CsvImporter(yearRepository, barrelRepository, sampleRepository, transactions)
    val xlsxExporter = XlsxExporter(yearRepository, barrelRepository, sampleRepository, transactions)
    val xlsxImporter = XlsxImporter(yearRepository, barrelRepository, sampleRepository, transactions)

    fun close() = database.close()
}
