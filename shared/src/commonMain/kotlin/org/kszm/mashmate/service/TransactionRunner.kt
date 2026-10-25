package org.kszm.mashmate.service

/** Runs a check and the write that depends on it as one unit, so no other write can slip in between. */
interface TransactionRunner {
    /** Runs [block] in a write transaction; rolls back if it throws. */
    suspend fun <R> write(block: suspend () -> R): R
}
