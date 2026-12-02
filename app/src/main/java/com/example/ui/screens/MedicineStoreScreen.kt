package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.Medicine
import com.example.data.model.PHARMACY_CATEGORIES
import com.example.data.model.UiState

enum class StoreSortOption(val label: String) {
    POPULAR("Popular"),
    PRICE_LOW_HIGH("Price: Low to High"),
    PRICE_HIGH_LOW("Price: High to Low"),
    DISCOUNT("Highest Discount"),
    NAME_AZ("Name A–Z")
}

enum class StoreRxFilter(val label: String) {
    ALL("All"),
    IN_STOCK("In Stock"),
    OTC_ONLY("OTC (No Rx)"),
    RX_ONLY("Rx Required")
}

@Composable
fun MedicineStoreScreen(
    medicinesState: UiState<List<Medicine>>,
    selectedCategory: String?,
    searchQuery: String,
    wishlistIds: List<String>,
    onCategoryChange: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onAddToCart: (Medicine) -> Unit,
    onToggleWishlist: (String) -> Unit,
    onViewDetails: (String) -> Unit
) {
    var sortOption by remember { mutableStateOf(StoreSortOption.POPULAR) }
    var rxFilter by remember { mutableStateOf(StoreRxFilter.ALL) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showFilterMenu by remember { mutableStateOf(false) }

    val categories = remember { listOf("All") + PHARMACY_CATEGORIES }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Search + Sort/Filter Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Search medicines, brands, compositions...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("store_search_input")
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    OutlinedButton(
                        onClick = { showSortMenu = true },
                        modifier = Modifier.testTag("store_sort_button")
                    ) {
                        Icon(Icons.Filled.Sort, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sort: ${sortOption.label}", style = MaterialTheme.typography.labelMedium)
                    }
                    DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                        StoreSortOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = {
                                    sortOption = option
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }

                Box {
                    OutlinedButton(
                        onClick = { showFilterMenu = true },
                        modifier = Modifier.testTag("store_filter_button")
                    ) {
                        Icon(Icons.Filled.FilterList, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Filter: ${rxFilter.label}", style = MaterialTheme.typography.labelMedium)
                    }
                    DropdownMenu(expanded = showFilterMenu, onDismissRequest = { showFilterMenu = false }) {
                        StoreRxFilter.entries.forEach { filter ->
                            DropdownMenuItem(
                                text = { Text(filter.label) },
                                onClick = {
                                    rxFilter = filter
                                    showFilterMenu = false
                                }
                            )
                        }
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { category ->
                    val isSelected = (selectedCategory ?: "All") == category
                    FilterChip(
                        selected = isSelected,
                        onClick = { onCategoryChange(category) },
                        label = { Text(category) },
                        modifier = Modifier.testTag("category_chip_$category")
                    )
                }
            }
        }

        when (medicinesState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                EmptyStateCard(
                    icon = Icons.Filled.Medication,
                    title = "Unable to load medicines",
                    subtitle = medicinesState.message,
                    modifier = Modifier.padding(16.dp)
                )
            }
            is UiState.Success -> {
                val filtered = remember(medicinesState.data, selectedCategory, searchQuery, sortOption, rxFilter) {
                    medicinesState.data
                        .filter { med ->
                            val catOk = selectedCategory.isNullOrBlank() || selectedCategory == "All" ||
                                med.category.equals(selectedCategory, ignoreCase = true)
                            val q = searchQuery.trim().lowercase()
                            val searchOk = q.isEmpty() ||
                                med.name.lowercase().contains(q) ||
                                med.brandName.lowercase().contains(q) ||
                                med.composition.lowercase().contains(q) ||
                                med.category.lowercase().contains(q)
                            val rxOk = when (rxFilter) {
                                StoreRxFilter.ALL -> true
                                StoreRxFilter.IN_STOCK -> med.stockQuantity > 0L
                                StoreRxFilter.OTC_ONLY -> !med.prescriptionRequired
                                StoreRxFilter.RX_ONLY -> med.prescriptionRequired
                            }
                            catOk && searchOk && rxOk
                        }
                        .let { list ->
                            when (sortOption) {
                                StoreSortOption.POPULAR -> list.sortedByDescending { (if (it.popular) 2 else 0) + (if (it.bestSeller) 1 else 0) }
                                StoreSortOption.PRICE_LOW_HIGH -> list.sortedBy { it.sellingPrice }
                                StoreSortOption.PRICE_HIGH_LOW -> list.sortedByDescending { it.sellingPrice }
                                StoreSortOption.DISCOUNT -> list.sortedByDescending { it.discountPercent }
                                StoreSortOption.NAME_AZ -> list.sortedBy { it.name.lowercase() }
                            }
                        }
                }

                if (filtered.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Filled.Search,
                        title = "No matching medicines",
                        subtitle = "Try clearing filters or searching by generic composition (e.g., Paracetamol, Calcium).",
                        actionLabel = "Reset Filters",
                        onAction = {
                            onCategoryChange("All")
                            onSearchQueryChange("")
                            rxFilter = StoreRxFilter.ALL
                        },
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    Text(
                        text = "${filtered.size} products available",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 180.dp),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { medicine ->
                            MedicineProductCard(
                                medicine = medicine,
                                isWishlisted = medicine.id in wishlistIds,
                                onToggleWishlist = { onToggleWishlist(medicine.id) },
                                onAddToCart = { onAddToCart(medicine) },
                                onViewDetails = { onViewDetails(medicine.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}
