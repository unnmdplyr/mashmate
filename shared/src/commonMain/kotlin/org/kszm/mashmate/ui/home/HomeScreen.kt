package org.kszm.mashmate.ui.home

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.kszm.mashmate.domain.Year
import org.kszm.mashmate.ui.components.AddPillChip
import org.kszm.mashmate.ui.components.InfoBanner
import org.kszm.mashmate.ui.components.MashCard
import org.kszm.mashmate.ui.components.PillChip
import org.kszm.mashmate.ui.components.SectionLabel
import org.kszm.mashmate.ui.icons.LucideIcons
import org.kszm.mashmate.ui.theme.MashColors
import org.kszm.mashmate.ui.theme.MashMateTheme
import kotlin.time.Instant

@Composable
fun HomeScreen(contentPadding: PaddingValues, viewModel: HomeViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeContent(state, contentPadding, onSelectYear = viewModel::selectYear, onAddCurrentYear = viewModel::addCurrentYear)
}

@Composable
private fun HomeContent(
    state: HomeState,
    contentPadding: PaddingValues,
    onSelectYear: (String) -> Unit,
    onAddCurrentYear: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 16.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.padding(horizontal = 4.dp)) {
            SectionLabel("Mash log")
            Text("MashMate", style = MaterialTheme.typography.displaySmall)
        }
        if (state.loading) return@Column

        SectionLabel("Season", Modifier.padding(start = 4.dp, top = 14.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.canAddCurrentYear) {
                AddPillChip(state.currentYear.toString(), onClick = onAddCurrentYear)
            }
            for (year in state.years) {
                PillChip(year.value.toString(), selected = year == state.selectedYear, onClick = { onSelectYear(year.id) })
            }
        }

        if (state.canAddCurrentYear) {
            StartSeasonCard(state.currentYear, onAddCurrentYear, Modifier.padding(top = 14.dp))
            InfoBanner("Only the current year", "Older years come in through import.", Modifier.fillMaxWidth())
        }

        val selected = state.selectedYear
        if (selected != null) {
            SectionLabel("Barrels · ${selected.value}", Modifier.padding(start = 4.dp, top = 14.dp))
            // Step 17 replaces this with the barrel list.
            MashCard(Modifier.fillMaxWidth()) {
                Text(
                    "The barrels of ${selected.value} will be listed here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** The big dark card offering to start the current year's season. */
@Composable
private fun StartSeasonCard(year: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick,
        modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.primary,
        shadowElevation = 3.dp,
    ) {
        Column(
            Modifier.padding(horizontal = 24.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(LucideIcons.Plus, contentDescription = null, Modifier.size(40.dp))
            Text(
                "Start the $year season",
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, fontWeight = FontWeight.Medium),
            )
            Text(
                "Add the current year, then add your first barrel.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = MashColors.OnPrimaryMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun previewYear(value: Int) =
    Year("y$value", value, Instant.parse("$value-01-01T00:00:00Z"), Instant.parse("$value-01-01T00:00:00Z"))

@Preview
@Composable
private fun HomeWithCurrentYearPreview() {
    MashMateTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            val years = listOf(previewYear(2026), previewYear(2025), previewYear(2024))
            HomeContent(HomeState(years, years.first(), 2026, loading = false), PaddingValues(), {}, {})
        }
    }
}

@Preview
@Composable
private fun HomeNewSeasonPreview() {
    MashMateTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            val years = listOf(previewYear(2025), previewYear(2024))
            HomeContent(HomeState(years, years.first(), 2026, loading = false), PaddingValues(), {}, {})
        }
    }
}
