package org.kszm.mashmate.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.kszm.mashmate.ui.theme.MashColors

/**
 * A labelled single-line field in the mockup's style: off-white, outlined, 14 dp corners.
 * With [maxLength], longer input is cut off and a "3/16" counter is shown. [error] turns the field red and
 * replaces [hint] under it. [suffix] is a unit after the value, e.g. "L". [containerColor] fills the field
 * (e.g. a metric's tint); the theme's background by default.
 */
@Composable
fun MashTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    maxLength: Int? = null,
    hint: String? = null,
    error: String? = null,
    suffix: String? = null,
    placeholder: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    containerColor: Color = MaterialTheme.colorScheme.background,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = typography.bodySmall, color = colors.onSurfaceVariant)
            if (maxLength != null) {
                Text("${value.length}/$maxLength", style = typography.bodySmall, color = colors.onSurfaceVariant)
            }
        }
        BasicTextField(
            value = value,
            onValueChange = { onValueChange(if (maxLength == null) it else it.take(maxLength)) },
            modifier = Modifier
                .fillMaxWidth()
                .semantics { if (error != null) error(error) },
            singleLine = true,
            textStyle = textStyle.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(
                capitalization = if (keyboardType == KeyboardType.Text) KeyboardCapitalization.Sentences else KeyboardCapitalization.None,
                keyboardType = keyboardType,
            ),
            decorationBox = { field ->
                Row(
                    Modifier
                        .heightIn(min = 48.dp)
                        .background(if (error != null) MashColors.ErrorContainer else containerColor, MaterialTheme.shapes.small)
                        .border(1.dp, if (error != null) colors.error else colors.outline, MaterialTheme.shapes.small)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(placeholder, style = typography.bodyMedium, color = colors.onSurfaceVariant)
                        }
                        field()
                    }
                    if (suffix != null) {
                        Text(suffix, style = typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }
            },
        )
        val below = error ?: hint
        if (below != null) {
            Text(
                below,
                style = typography.labelSmall,
                color = if (error != null) colors.error else colors.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
        }
    }
}
