package org.kszm.mashmate.data

import androidx.room3.withReadTransaction
import androidx.room3.withWriteTransaction
import org.kszm.mashmate.data.db.MashMateDatabase
import org.kszm.mashmate.service.TransactionRunner

// SQLite has a single writer, so an immediate transaction makes concurrent writes wait for each other.
class RoomTransactionRunner(private val database: MashMateDatabase) : TransactionRunner {
    override suspend fun <R> write(block: suspend () -> R): R = database.withWriteTransaction { block() }
    override suspend fun <R> read(block: suspend () -> R): R = database.withReadTransaction { block() }
}
