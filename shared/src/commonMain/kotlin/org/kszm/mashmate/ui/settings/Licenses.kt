package org.kszm.mashmate.ui.settings

/** What a licenses entry is: something bundled as is (a font, icons), or a code library. */
enum class LicenseKind { ASSET, LIBRARY }

/** One license a component is used under; [content] is its full text, [spdxId] its short id, e.g. "Apache-2.0". */
data class LicenseText(val name: String, val content: String, val url: String?, val spdxId: String? = null) {
    /** For the list's chips: the SPDX id when there is one, it is shorter than most names. */
    val shortName: String get() = spdxId ?: name
}

/** A third-party component of the app with its licenses, for the Open-source licenses screen. */
data class LicenseEntry(
    val id: String,
    val name: String,
    val version: String,
    val author: String,
    val description: String,
    val website: String?,
    val kind: LicenseKind,
    val licenses: List<LicenseText>,
) {
    /** "Apache License 2.0", or "MIT / ISC" for more than one. */
    val licenseNames: String get() = licenses.joinToString(" / ") { it.name }

    /** "Apache-2.0", or "MIT / ISC" for more than one. */
    val licenseIds: String get() = licenses.joinToString(" / ") { it.shortName }
}

/** Where the entries come from: on Android, the list the build collects (AboutLibraries) plus fonts and icons. */
interface LicenseSource {
    suspend fun load(): List<LicenseEntry>
}

/** The entries as the screen lists them: fonts and icons first, then the libraries, each by name. */
data class LicenseSections(val assets: List<LicenseEntry>, val libraries: List<LicenseEntry>) {
    companion object {
        fun of(entries: List<LicenseEntry>): LicenseSections {
            val sorted = entries.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
            return LicenseSections(sorted.filter { it.kind == LicenseKind.ASSET }, sorted.filter { it.kind == LicenseKind.LIBRARY })
        }
    }
}

/** The app's own details for the About section. */
data class AppInfo(val versionName: String)
