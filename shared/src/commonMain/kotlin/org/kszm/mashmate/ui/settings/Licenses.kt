package org.kszm.mashmate.ui.settings

/** What a licenses entry is: something bundled as is (a font, icons), or a code library. */
enum class LicenseKind { ASSET, LIBRARY }

/** One license a component is used under; [content] is its full text, [spdxId] its short id, e.g. "Apache-2.0". */
data class LicenseText(val name: String, val content: String, val url: String?, val spdxId: String? = null) {
    /** For the list's chips: the SPDX id when there is one, it is shorter than most names. */
    val shortName: String get() = spdxId ?: name
}

/** One published part of a library, e.g. "io.insert-koin:koin-core" 4.2.2. */
data class LicenseModule(val id: String, val version: String)

/**
 * A third-party component of the app with its licenses, for the Open-source licenses screen. A library published
 * as several modules under one name (Koin, Compose UI from JetBrains and from Google) is one entry with all its
 * [modules]; [id] is its first module's.
 */
data class LicenseEntry(
    val id: String,
    val name: String,
    val author: String,
    val description: String,
    val website: String?,
    val kind: LicenseKind,
    val licenses: List<LicenseText>,
    val modules: List<LicenseModule>,
) {
    /** "Apache License 2.0", or "MIT / ISC" for more than one. */
    val licenseNames: String get() = licenses.joinToString(" / ") { it.name }

    /** "Apache-2.0", or "MIT / ISC" for more than one. */
    val licenseIds: String get() = licenses.joinToString(" / ") { it.shortName }

    /** "4.2.2", or "1.12.1 / 1.12.2" when the modules differ. */
    val versions: String get() = modules.map { it.version }.filter { it.isNotBlank() }.distinct().joinToString(" / ")

    companion object {
        /** A single-module entry, as the build lists each library. */
        fun single(
            id: String, name: String, version: String, author: String, description: String, website: String?,
            kind: LicenseKind, licenses: List<LicenseText>,
        ) = LicenseEntry(id, name, author, description, website, kind, licenses, listOf(LicenseModule(id, version)))

        /**
         * Joins the entries that have the same name (ignoring case) into one. Their licenses have been the same
         * so far; should they differ, all of them are kept.
         */
        fun merge(entries: List<LicenseEntry>): List<LicenseEntry> =
            entries.groupBy { it.kind to it.name.lowercase() }.values.map { unsorted ->
                if (unsorted.size == 1) return@map unsorted.single()
                // By module id, so versions, authors and modules all come in the same order.
                val group = unsorted.sortedBy { it.id }
                val first = group.first()
                first.copy(
                    author = group.map { it.author }.filter { it.isNotBlank() }.distinct().joinToString(" / "),
                    description = group.firstOrNull { it.description.isNotBlank() }?.description.orEmpty(),
                    website = group.firstNotNullOfOrNull { it.website },
                    licenses = group.flatMap { it.licenses }.distinctBy { it.shortName to it.content },
                    modules = group.flatMap { it.modules },
                )
            }
    }
}

/** Where the entries come from: on Android, the list the build collects (AboutLibraries) plus fonts and icons. */
interface LicenseSource {
    suspend fun load(): List<LicenseEntry>
}

/** The entries as the screen lists them, same-name ones merged: fonts and icons first, then the libraries, each by name. */
data class LicenseSections(val assets: List<LicenseEntry>, val libraries: List<LicenseEntry>) {
    /** The entry [id] names: a merged entry is found by any of its modules. */
    fun find(id: String): LicenseEntry? = (assets + libraries).find { entry -> entry.id == id || entry.modules.any { it.id == id } }

    companion object {
        fun of(entries: List<LicenseEntry>): LicenseSections {
            val sorted = LicenseEntry.merge(entries).sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
            return LicenseSections(sorted.filter { it.kind == LicenseKind.ASSET }, sorted.filter { it.kind == LicenseKind.LIBRARY })
        }
    }
}

/** The app's own details for the About section. */
data class AppInfo(val versionName: String)
