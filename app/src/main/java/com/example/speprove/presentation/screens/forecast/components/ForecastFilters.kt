package com.example.speprove.presentation.screens.forecast.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.domain.models.forecast.ForecastFilter
import com.example.speprove.domain.models.forecast.ForecastOrder
import com.example.speprove.presentation.common.components.DropdownFilterChip
import com.example.speprove.presentation.common.components.FilterOption
import java.util.Calendar

@Composable
internal fun ForecastFilters(filter: ForecastFilter, onFilterChange: (ForecastFilter) -> Unit) {
    val allYears = stringResource(R.string.forecast_all_years)
    val years = remember(allYears) {
        val latestYear = Calendar.getInstance().get(Calendar.YEAR) + 1
        buildList<FilterOption<Int?>> {
            add(FilterOption(null, allYears))
            for (year in latestYear downTo 2020) add(FilterOption(year, year.toString()))
        }
    }
    val newest = stringResource(R.string.forecast_newest)
    val oldest = stringResource(R.string.forecast_oldest)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DropdownFilterChip(
            options = years,
            active = filter.year != null,
            label = filter.year?.toString() ?: allYears,
            onSelected = { onFilterChange(filter.copy(year = it)) }
        )
        DropdownFilterChip(
            options = listOf(FilterOption(ForecastOrder.NEWEST, newest), FilterOption(ForecastOrder.OLDEST, oldest)),
            active = filter.order != ForecastOrder.NEWEST,
            label = if (filter.order == ForecastOrder.NEWEST) newest else oldest,
            onSelected = { onFilterChange(filter.copy(order = it)) }
        )
    }
}
