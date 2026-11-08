package org.kszm.mashmate.ui.settings

import android.content.Context
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.util.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The licenses list the AboutLibraries Gradle plugin collects into the app's res/raw/aboutlibraries.json:
 * every library in the app, plus the fonts and icons added in androidApp/aboutlibraries (tagged "asset").
 */
class AboutLibrariesSource(private val context: Context) : LicenseSource {
    private val entries by lazy {
        Libs.Builder().withContext(context).build().libraries.map { it.toEntry() }
    }

    override suspend fun load(): List<LicenseEntry> = withContext(Dispatchers.IO) { entries }

    private fun Library.toEntry(): LicenseEntry {
        // A license added in androidApp/aboutlibraries carries its text; the plugin keeps the ones it found in the
        // library's POM too (e.g. GPL for stax-api, used under CDDL), without text. Those are left out when a text exists.
        val withText = licenses.filter { !it.licenseContent.isNullOrBlank() }
        return LicenseEntry.single(
            id = uniqueId,
            name = name,
            version = artifactVersion.orEmpty(),
            author = organization?.name ?: developers.firstNotNullOfOrNull { it.name }.orEmpty(),
            description = description.orEmpty(),
            website = website,
            kind = if (tag == ASSET_TAG) LicenseKind.ASSET else LicenseKind.LIBRARY,
            licenses = withText.ifEmpty { licenses }.map { LicenseText(it.name, it.licenseContent.orEmpty(), it.url, it.spdxId) },
        )
    }

    private companion object {
        const val ASSET_TAG = "asset"
    }
}
