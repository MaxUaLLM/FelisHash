package com.felishash.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.felishash.app.engine.HashMode
import com.felishash.app.engine.HashModeCatalog
import com.felishash.app.ui.theme.FelisColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HashModePickerSheet(
    modes: List<HashMode>,
    selectedModeId: Int,
    onSelect: (HashMode) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Popular") }

    val categories = remember(modes) {
        listOf("Popular", "All") + modes.map { it.category }.distinct().sorted()
    }

    val filtered = remember(modes, query, selectedCategory) {
        val q = query.trim().lowercase()
        val base = when {
            q.isNotEmpty() -> modes
            selectedCategory == "Popular" -> {
                val idOrder = HashModeCatalog.popularIds.withIndex().associate { it.value to it.index }
                modes.filter { idOrder.containsKey(it.id) }.sortedBy { idOrder[it.id] ?: 999 }
            }
            selectedCategory == "All" -> modes
            else -> modes.filter { it.category == selectedCategory }
        }
        if (q.isEmpty()) base
        else base.filter {
            it.id.toString().contains(q) ||
                it.name.lowercase().contains(q) ||
                it.category.lowercase().contains(q) ||
                it.recipe.lowercase().contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = FelisColors.ObsidianElevated,
        contentColor = FelisColors.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = "Hash Modes",
                        style = MaterialTheme.typography.headlineMedium,
                        color = FelisColors.TextPrimary
                    )
                    Text(
                        text = "${modes.size} algorithms compiled for arm64-v8a",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FelisColors.TextSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search by -m ID, algorithm, e.g. 22000, bcrypt, MD5...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FelisColors.LynxAmber,
                    unfocusedBorderColor = FelisColors.SlateStroke,
                    focusedContainerColor = FelisColors.SlateCard,
                    unfocusedContainerColor = FelisColors.SlateCard
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(10.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(categories) { cat ->
                    val active = query.isBlank() && selectedCategory == cat
                    FilterChip(
                        selected = active,
                        onClick = {
                            query = ""
                            selectedCategory = cat
                        },
                        label = { Text(cat) },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FelisColors.LynxAmberContainer,
                            selectedLabelColor = FelisColors.LynxGold
                        )
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(filtered, key = { it.id }) { mode ->
                    val isSelected = mode.id == selectedModeId
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (isSelected) FelisColors.LynxAmberContainer.copy(alpha = 0.55f) else FelisColors.SlateCard,
                        tonalElevation = if (isSelected) 4.dp else 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelect(mode)
                                onDismiss()
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (isSelected) FelisColors.LynxAmber else FelisColors.SlateHigh
                            ) {
                                Text(
                                    text = "-m ${mode.id}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (isSelected) FelisColors.Obsidian else FelisColors.OpenClCyan,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mode.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = FelisColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(mode.category)
                                        if (mode.recipe.isNotBlank()) {
                                            append(" • ")
                                            append(mode.recipe)
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FelisColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = FelisColors.LynxGold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
