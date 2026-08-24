package de.wobilix.mytimetagging

import androidx.compose.runtime.*
import de.wobilix.ui.components.WobilixDropdownSelector
import mytimetagging.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun YearSelector(viewModel: TimeTaggingViewModel) {
    val selectedYear by viewModel.selectedYear.collectAsState()
    val availableYears by viewModel.availableYears.collectAsState()

    if (availableYears.isEmpty()) return

    WobilixDropdownSelector(
        selectedItem = selectedYear,
        items = availableYears,
        onItemSelected = { viewModel.setSelectedYear(it) },
        labelProvider = { it?.toString() ?: stringResource(Res.string.label_year_all) },
        nullLabel = stringResource(Res.string.label_year_all)
    )
}
