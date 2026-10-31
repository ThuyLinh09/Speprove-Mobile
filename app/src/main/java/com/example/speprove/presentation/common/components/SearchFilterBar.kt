package com.example.speprove.presentation.common.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.speprove.R
import com.example.speprove.presentation.ui.theme.SpeproveTheme

data class FilterOption<T>(val value: T, val label: String)

@Composable
fun <T> SearchFilterBar(
    query: String,
    onQueryChange: (String) -> Unit,
    options: List<FilterOption<T>>,
    selectedFilter: T,
    onFilterChange: (T) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = stringResource(R.string.search),
    enabled: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.weight(1.3f),
            enabled = enabled,
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            placeholder = { Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(enabled = enabled, onClick = { onQueryChange("") }) {
                    Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.clear_search))
                }
            }
        )
        if (options.isNotEmpty()) {
            Box(modifier = Modifier.weight(1f)) {
                OutlinedButton(
                    onClick = { expanded = true },
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (enabled) MaterialTheme.colorScheme.outline
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Text(
                        options.firstOrNull { it.value == selectedFilter }?.label ?: stringResource(R.string.filter),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (enabled) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = expanded && enabled, onDismissRequest = { expanded = false }) {
                    options.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.label) },
                            onClick = {
                                expanded = false
                                onFilterChange(option.value)
                            },
                            trailingIcon = {
                                if (selectedFilter == option.value) Icon(Icons.Default.Check,
                                    contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Search and filter", widthDp = 360, showBackground = true)
@Preview(name = "Search and filter · Dark", widthDp = 360, showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SearchFilterBarPreview() {
    SpeproveTheme {
        var query by remember { mutableStateOf("") }
        var selected by remember { mutableStateOf("all") }
        SearchFilterBar(
            query = query, onQueryChange = { query = it },
            options = listOf(FilterOption("all", "Tất cả"), FilterOption("active", "Đang hoạt động")),
            selectedFilter = selected, onFilterChange = { selected = it },
            modifier = Modifier.padding(16.dp)
        )
    }
}
