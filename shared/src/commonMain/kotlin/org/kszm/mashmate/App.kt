package org.kszm.mashmate

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import org.kszm.mashmate.ui.theme.MashMateTheme
import org.kszm.mashmate.ui.theme.ThemeGallery

// Shows the theme gallery until the screens exist (step 16).
@Composable
@Preview
fun App() {
    MashMateTheme {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            ThemeGallery(Modifier.safeDrawingPadding())
        }
    }
}
