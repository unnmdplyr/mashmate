package org.kszm.mashmate.service

import kotlin.uuid.Uuid

/** Creates entity ids. Replaceable so tests can use predictable ids. */
fun interface IdGenerator {
    fun newId(): String

    companion object {
        val Uuids = IdGenerator { Uuid.random().toString() }
    }
}

/** Trims the text and turns an empty result into null, for optional text fields. */
internal fun String?.trimToNull(): String? = this?.trim()?.ifEmpty { null }
