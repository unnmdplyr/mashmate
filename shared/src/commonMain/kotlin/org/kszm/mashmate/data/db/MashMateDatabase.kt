package org.kszm.mashmate.data.db

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

@Database(entities = [YearEntity::class, BarrelEntity::class, SampleEntity::class], version = 1)
@ConstructedBy(MashMateDatabaseConstructor::class)
abstract class MashMateDatabase : RoomDatabase() {
    abstract fun yearDao(): YearDao
    abstract fun barrelDao(): BarrelDao
    abstract fun sampleDao(): SampleDao

    companion object {
        const val FILE_NAME = "mashmate.db"
    }
}

// Room generates the actual implementation.
@Suppress("KotlinNoActualForExpect")
expect object MashMateDatabaseConstructor : RoomDatabaseConstructor<MashMateDatabase> {
    override fun initialize(): MashMateDatabase
}

/** Settings shared by the app and the tests: bundled SQLite and queries off the main thread. */
fun RoomDatabase.Builder<MashMateDatabase>.buildMashMateDatabase(): MashMateDatabase =
    setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
