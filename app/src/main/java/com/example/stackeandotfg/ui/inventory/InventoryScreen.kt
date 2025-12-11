package com.example.stackeandotfg.ui.inventory

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.stackeandotfg.data.model.Product
import com.example.stackeandotfg.ui.components.EmptyState
import com.example.stackeandotfg.ui.components.ErrorBanner
import com.example.stackeandotfg.ui.components.InfoBanner
import com.example.stackeandotfg.util.FullDateFormatter
import com.example.stackeandotfg.util.toLocalDate
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun InventoryScreen(
    viewModel: InventoryViewModel = viewModel(),
    onBack: (() -> Unit)? = null
) {
    // ✅ NUEVO: fallback elegante al back del sistema
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val handleBack: () -> Unit = onBack ?: { backDispatcher?.onBackPressed() }

    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }

    val products = remember(state.products, state.query, state.filter, state.sort) {
        viewModel.filteredProducts()
    }

    val snackbarHostState = remember { SnackbarHostState() }

    val totalCount = state.products.size
    val favCount = state.products.count { it.isPinned }
    val today = remember { LocalDate.now() }
    val soonCount = state.products.count { p ->
        p.expiryDate?.toLocalDate()?.let { !it.isAfter(today.plusDays(3)) } ?: false
    }
    val lowCount = state.products.count { it.quantity <= 1.0 }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                // ✅ NUEVO: flecha arriba izquierda
                navigationIcon = {
                    IconButton(onClick = handleBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                },
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Despensa")
                        Text(
                            text = "Control simple, visual y rápido",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refrescar")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingProduct = null
                    viewModel.clearImageSuggestions()
                    showCreateDialog = true
                }
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Añadir producto")
            }
        }
    ) { padding ->

        val pageGradient = Brush.verticalGradient(
            listOf(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.07f),
                MaterialTheme.colorScheme.background
            )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(pageGradient)
        ) {

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 12.dp,
                    bottom = 18.dp
                ),
                modifier = Modifier.fillMaxSize()
            ) {

                state.error?.let { msg ->
                    item {
                        ErrorBanner(message = msg, onDismiss = { viewModel.clearMessage() })
                    }
                }
                state.infoMessage?.let { msg ->
                    item {
                        InfoBanner(message = msg, onDismiss = { viewModel.clearMessage() })
                    }
                }

                stickyHeader {
                    Surface(
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.98f),
                        tonalElevation = 0.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                        ) {
                            InventoryHero(
                                total = totalCount,
                                favs = favCount,
                                soon = soonCount,
                                low = lowCount
                            )
                        }
                    }
                }

                stickyHeader {
                    Surface(
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.98f),
                        tonalElevation = 0.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                        ) {
                            SearchFilterSortRow(
                                query = state.query,
                                onQueryChange = viewModel::onQueryChange,
                                filter = state.filter,
                                onFilterChange = viewModel::onFilterChange,
                                sort = state.sort,
                                onSortChange = viewModel::onSortChange
                            )
                        }
                    }
                }

                item {
                    AnimatedVisibility(visible = state.loading) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }

                if (!state.loading && products.isEmpty()) {
                    item {
                        EmptyState(
                            icon = Icons.Filled.Inventory2,
                            title = "Tu despensa está tranquila",
                            description = if (state.products.isEmpty())
                                "Añade tus productos comprados y mantén el control."
                            else
                                "No hay resultados para este filtro o búsqueda.",
                            modifier = Modifier
                                .fillParentMaxSize()
                                .padding(top = 24.dp)
                        )
                    }
                } else {
                    items(products, key = { it.id }) { product ->

                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (value == SwipeToDismissBoxValue.EndToStart) {
                                    viewModel.deleteProduct(product)

                                    scope.launch {
                                        val result = snackbarHostState.showSnackbar(
                                            message = "Eliminado: ${product.name}",
                                            actionLabel = "Deshacer",
                                            duration = SnackbarDuration.Short
                                        )
                                        if (result == SnackbarResult.ActionPerformed) {
                                            viewModel.restoreProduct(product)
                                        }
                                    }
                                    true
                                } else false
                            }
                        )

                        SwipeToDismissBox(
                            state = dismissState,
                            backgroundContent = { DismissDeleteBackground() },
                            content = {
                                InventoryProductCard(
                                    product = product,
                                    onEdit = {
                                        editingProduct = product
                                        viewModel.clearImageSuggestions()
                                        showCreateDialog = true
                                    },
                                    onDelete = {
                                        viewModel.deleteProduct(product)
                                        scope.launch {
                                            val result = snackbarHostState.showSnackbar(
                                                message = "Eliminado: ${product.name}",
                                                actionLabel = "Deshacer",
                                                duration = SnackbarDuration.Short
                                            )
                                            if (result == SnackbarResult.ActionPerformed) {
                                                viewModel.restoreProduct(product)
                                            }
                                        }
                                    },
                                    onToggleFav = { viewModel.toggleFavorite(product) },
                                    onAddToList = { viewModel.openAddToListPicker(product) }
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        ProductCreateEditDialog(
            initial = editingProduct,
            saving = state.saving,
            suggestedImages = state.suggestedImages,
            suggestionsLoading = state.suggestionsLoading,
            onNameForSuggestions = viewModel::onNameForImageSuggestions,
            onRefreshSuggestions = viewModel::refreshImageSuggestions,
            onDismiss = {
                showCreateDialog = false
                editingProduct = null
                viewModel.clearImageSuggestions()
            },
            onSave = { name, qty, unit, category, price, purchase, expiry, barcode, photoUrl ->
                val editing = editingProduct
                if (editing == null) {
                    viewModel.createProduct(
                        name = name,
                        quantityText = qty,
                        unit = unit,
                        category = category,
                        priceText = price,
                        purchaseDate = purchase,
                        expiryDate = expiry,
                        barcode = barcode,
                        photoUrl = photoUrl
                    )
                } else {
                    viewModel.updateProduct(
                        original = editing,
                        name = name,
                        quantityText = qty,
                        unit = unit,
                        category = category,
                        priceText = price,
                        purchaseDate = purchase,
                        expiryDate = expiry,
                        barcode = barcode,
                        photoUrl = photoUrl
                    )
                }
                Toast.makeText(context, "Guardado", Toast.LENGTH_SHORT).show()
                showCreateDialog = false
                editingProduct = null
                viewModel.clearImageSuggestions()
            }
        )
    }

    if (state.showListPicker) {
        SelectShoppingListDialog(
            lists = state.lists,
            onDismiss = { viewModel.closeAddToListPicker() },
            onConfirm = { list ->
                viewModel.addPendingProductToList(list, 1.0)
            }
        )
    }
}

/* ----------------------------- */
/* ----------- HERO ------------ */
/* ----------------------------- */

@Composable
private fun InventoryHero(
    total: Int,
    favs: Int,
    soon: Int,
    low: Int
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.secondaryContainer
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Tu despensa, de un vistazo",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "Revisa alertas y mantén tu inventario en orden.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HeroKpiChip(
                        icon = Icons.Filled.Inventory2,
                        label = "Productos",
                        value = total.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    HeroKpiChip(
                        icon = Icons.Filled.Star,
                        label = "Favoritos",
                        value = favs.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HeroKpiChip(
                        icon = Icons.Filled.Schedule,
                        label = "Caducan pronto",
                        value = soon.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    HeroKpiChip(
                        icon = Icons.Filled.Warning,
                        label = "Bajo stock",
                        value = low.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroKpiChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.18f),
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }
        }
    }
}

/* --------------------------------------------- */
/* ---- SEARCH + FILTROS + ORDEN (BOTTOM SHEET) -*/
/* --------------------------------------------- */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchFilterSortRow(
    query: String,
    onQueryChange: (String) -> Unit,
    filter: InventoryFilter,
    onFilterChange: (InventoryFilter) -> Unit,
    sort: InventorySort,
    onSortChange: (InventorySort) -> Unit
) {
    var showSheet by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    label = { Text("Buscar") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                )

                FilledTonalIconButton(
                    onClick = { showSheet = true },
                    modifier = Modifier.size(46.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.FilterList,
                        contentDescription = "Filtros y orden"
                    )
                }
            }

            val filterText = when (filter) {
                InventoryFilter.ALL -> "Todos"
                InventoryFilter.LOW_STOCK -> "Bajo stock"
                InventoryFilter.SOON -> "Caducan pronto"
                InventoryFilter.FAVS -> "Favoritos"
            }
            val sortText = when (sort) {
                InventorySort.EXPIRY_ASC -> "Caducidad"
                InventorySort.CATEGORY_ASC -> "Categoría"
                InventorySort.FAVS_FIRST -> "Favoritos"
            }

            Text(
                text = "Filtro: $filterText · Orden: $sortText",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }

    if (showSheet) {
        FiltersSortBottomSheet(
            currentFilter = filter,
            onFilterChange = onFilterChange,
            currentSort = sort,
            onSortChange = onSortChange,
            onDismiss = { showSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FiltersSortBottomSheet(
    currentFilter: InventoryFilter,
    onFilterChange: (InventoryFilter) -> Unit,
    currentSort: InventorySort,
    onSortChange: (InventorySort) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var filtersExpanded by remember { mutableStateOf(true) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Filtros y orden",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { filtersExpanded = !filtersExpanded }) {
                    Text(if (filtersExpanded) "Ocultar filtros" else "Mostrar filtros")
                }
            }

            AnimatedVisibility(visible = filtersExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Filtros",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        FilterChip(
                            selected = currentFilter == InventoryFilter.ALL,
                            onClick = { onFilterChange(InventoryFilter.ALL) },
                            label = { Text("Todos") },
                            leadingIcon = {
                                if (currentFilter == InventoryFilter.ALL) {
                                    Icon(Icons.Filled.Check, contentDescription = null)
                                }
                            }
                        )
                        FilterChip(
                            selected = currentFilter == InventoryFilter.LOW_STOCK,
                            onClick = { onFilterChange(InventoryFilter.LOW_STOCK) },
                            label = { Text("Bajo stock") },
                            leadingIcon = { Icon(Icons.Filled.Warning, contentDescription = null) }
                        )
                        FilterChip(
                            selected = currentFilter == InventoryFilter.SOON,
                            onClick = { onFilterChange(InventoryFilter.SOON) },
                            label = { Text("Caduca pronto") },
                            leadingIcon = { Icon(Icons.Filled.Schedule, contentDescription = null) }
                        )
                        FilterChip(
                            selected = currentFilter == InventoryFilter.FAVS,
                            onClick = { onFilterChange(InventoryFilter.FAVS) },
                            label = { Text("Favoritos") },
                            leadingIcon = { Icon(Icons.Filled.Star, contentDescription = null) }
                        )
                    }
                }
            }

            HorizontalDivider()

            Text(
                text = "Orden",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )

            SortRadioRow(
                selected = currentSort == InventorySort.EXPIRY_ASC,
                title = "Caducidad",
                subtitle = "Lo más urgente primero",
                onClick = { onSortChange(InventorySort.EXPIRY_ASC) }
            )

            SortRadioRow(
                selected = currentSort == InventorySort.CATEGORY_ASC,
                title = "Categoría",
                subtitle = "Agrupado por tipo de producto",
                onClick = { onSortChange(InventorySort.CATEGORY_ASC) }
            )

            SortRadioRow(
                selected = currentSort == InventorySort.FAVS_FIRST,
                title = "Favoritos primero",
                subtitle = "Tus imprescindibles arriba",
                onClick = { onSortChange(InventorySort.FAVS_FIRST) }
            )

            Spacer(Modifier.heightIn(min = 8.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Aplicar y cerrar")
            }
        }
    }
}

@Composable
private fun SortRadioRow(
    selected: Boolean,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected)
            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
        else
            MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Sort,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/* ----------------------------- */
/* -------- PRODUCT CARD -------- */
/* ----------------------------- */

@Composable
private fun InventoryProductCard(
    product: Product,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleFav: () -> Unit,
    onAddToList: () -> Unit
) {
    val now = LocalDate.now()
    val expiryLocal = product.expiryDate?.toLocalDate()

    val lowStock = product.quantity <= 1.0
    val soon = expiryLocal?.let { !it.isAfter(now.plusDays(3)) } ?: false
    val expiryText = expiryLocal?.let { FullDateFormatter.format(it) } ?: "—"

    val cardShape: Shape = RoundedCornerShape(20.dp)

    Card(
        onClick = onEdit,
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ProductThumb(
                    name = product.name,
                    photoUrl = product.photoUrl
                )

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (product.isPinned) {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Text(
                        text = "Cantidad: ${product.quantity} ${product.unit}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    product.category?.takeIf { it.isNotBlank() }?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = onToggleFav) {
                    Icon(
                        imageVector = if (product.isPinned) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = "Favorito",
                        tint = if (product.isPinned)
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (lowStock) {
                    StatusBadge(
                        icon = Icons.Filled.Warning,
                        text = "Bajo stock",
                        container = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                    )
                }
                if (soon) {
                    StatusBadge(
                        icon = Icons.Filled.Schedule,
                        text = "Caduca pronto",
                        container = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Event,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Caducidad",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = expiryText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onAddToList,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ListAlt, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("A lista")
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Eliminar",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun ProductThumb(
    name: String,
    photoUrl: String?
) {
    val shape = RoundedCornerShape(14.dp)

    if (!photoUrl.isNullOrBlank()) {
        AsyncImage(
            model = photoUrl,
            contentDescription = name,
            modifier = Modifier
                .size(62.dp)
                .clip(shape),
            contentScale = ContentScale.Crop
        )
    } else {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.secondaryContainer
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = name.trim().take(1).uppercase(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun StatusBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    container: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = container
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun DismissDeleteBackground() {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 88.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        }
    }
}

/* --------------------------------------------- */
/* ---- DIALOG CREAR/EDITAR + SUGERENCIAS FOTO -- */
/* --------------------------------------------- */

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductCreateEditDialog(
    initial: Product?,
    saving: Boolean,
    suggestedImages: List<String>,
    suggestionsLoading: Boolean,
    onNameForSuggestions: (String) -> Unit,
    onRefreshSuggestions: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        qty: String,
        unit: String,
        category: String,
        price: String,
        purchaseDate: LocalDate?,
        expiryDate: LocalDate?,
        barcode: String?,
        photoUrl: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auth = remember { FirebaseAuth.getInstance() }
    val storage = remember { FirebaseStorage.getInstance() }

    var name by remember { mutableStateOf(initial?.name ?: "") }
    var qty by remember { mutableStateOf((initial?.quantity ?: 1.0).toString()) }
    var unit by remember { mutableStateOf(initial?.unit ?: "uds") }
    var category by remember { mutableStateOf(initial?.category ?: "") }
    var price by remember { mutableStateOf(initial?.price?.toString() ?: "") }
    var barcode by remember { mutableStateOf(initial?.barcode ?: "") }

    var purchaseDate by remember { mutableStateOf(initial?.purchaseDate?.toLocalDate()) }
    var expiryDate by remember { mutableStateOf(initial?.expiryDate?.toLocalDate()) }

    var showPurchasePicker by remember { mutableStateOf(false) }
    var showExpiryPicker by remember { mutableStateOf(false) }
    var showError by remember { mutableStateOf(false) }

    var photoUrl by remember { mutableStateOf(initial?.photoUrl) }
    var uploading by remember { mutableStateOf(false) }

    LaunchedEffect(name, photoUrl) {
        if (photoUrl.isNullOrBlank()) {
            onNameForSuggestions(name)
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        val user = auth.currentUser
        if (uri != null && user != null) {
            scope.launch {
                try {
                    uploading = true
                    val ref = storage.reference
                        .child("inventoryImages/${user.uid}/${System.currentTimeMillis()}.jpg")
                    ref.putFile(uri).await()
                    val download = ref.downloadUrl.await()
                    photoUrl = download.toString()
                    Toast.makeText(context, "Imagen añadida", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(
                        context,
                        e.message ?: "Error al subir imagen",
                        Toast.LENGTH_SHORT
                    ).show()
                } finally {
                    uploading = false
                }
            }
        }
    }

    BasicAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (initial == null) "Añadir a despensa" else "Editar producto",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!photoUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = photoUrl,
                                        contentDescription = "Foto producto",
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.PhotoCamera,
                                        contentDescription = null
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Foto del producto",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Opcional, para reconocerlo rápido.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            OutlinedButton(
                                onClick = { imagePickerLauncher.launch("image/*") },
                                enabled = !uploading
                            ) {
                                if (uploading) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Text("Subir")
                                }
                            }
                        }

                        if (photoUrl.isNullOrBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Sugerencias",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(
                                    onClick = { onRefreshSuggestions(name) },
                                    enabled = name.isNotBlank() && !suggestionsLoading
                                ) {
                                    Text("Refrescar")
                                }
                            }

                            if (suggestionsLoading) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Buscando imágenes…",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                SuggestedImagesRow(
                                    images = suggestedImages,
                                    onPick = { chosen -> photoUrl = chosen }
                                )

                                if (name.isNotBlank() && suggestedImages.isEmpty()) {
                                    Text(
                                        text = "No hay sugerencias por ahora.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; showError = false },
                    label = { Text("Nombre") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = qty,
                        onValueChange = { qty = it },
                        label = { Text("Cantidad") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unidad") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Categoría (opcional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it },
                    label = { Text("Precio (opcional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = barcode,
                    onValueChange = { barcode = it },
                    label = { Text("Código de barras (opcional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()

                Text(
                    text = "Fechas",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )

                OutlinedTextField(
                    value = purchaseDate?.let { FullDateFormatter.format(it) } ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Fecha de compra (opcional)") },
                    placeholder = { Text("Seleccionar") },
                    trailingIcon = {
                        TextButton(onClick = { showPurchasePicker = true }) { Text("Elegir") }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = expiryDate?.let { FullDateFormatter.format(it) } ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Fecha de caducidad (obligatoria)") },
                    placeholder = { Text("Seleccionar") },
                    trailingIcon = {
                        TextButton(onClick = { showExpiryPicker = true }) { Text("Elegir") }
                    },
                    isError = showError && expiryDate == null,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (showError) {
                    Text(
                        text = "Nombre y caducidad son obligatorios.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancelar") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = !saving,
                        onClick = {
                            if (name.isBlank() || expiryDate == null) {
                                showError = true
                            } else {
                                onSave(
                                    name.trim(),
                                    qty,
                                    unit,
                                    category.trim(),
                                    price,
                                    purchaseDate,
                                    expiryDate,
                                    barcode.ifBlank { null },
                                    photoUrl
                                )
                            }
                        }
                    ) { Text("Guardar") }
                }
            }
        }
    }

    if (showPurchasePicker) {
        val initMillis = purchaseDate?.atStartOfDay(ZoneId.systemDefault())
            ?.toInstant()?.toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initMillis)

        DatePickerDialog(
            onDismissRequest = { showPurchasePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    purchaseDate = pickerState.selectedDateMillis?.let { ms ->
                        Instant.ofEpochMilli(ms)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                    }
                    showPurchasePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showPurchasePicker = false }) { Text("Cancelar") }
            }
        ) { DatePicker(state = pickerState) }
    }

    if (showExpiryPicker) {
        val initMillis = expiryDate?.atStartOfDay(ZoneId.systemDefault())
            ?.toInstant()?.toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initMillis)

        DatePickerDialog(
            onDismissRequest = { showExpiryPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    expiryDate = pickerState.selectedDateMillis?.let { ms ->
                        Instant.ofEpochMilli(ms)
                            .atZone(ZoneId.systemDefault())
                            .toLocalDate()
                    }
                    showError = false
                    showExpiryPicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showExpiryPicker = false }) { Text("Cancelar") }
            }
        ) { DatePicker(state = pickerState) }
    }
}

@Composable
private fun SuggestedImagesRow(
    images: List<String>,
    onPick: (String) -> Unit
) {
    if (images.isEmpty()) return

    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        images.take(3).forEach { url ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                tonalElevation = 1.dp,
                modifier = Modifier
                    .size(64.dp)
                    .clickable { onPick(url) }
            ) {
                AsyncImage(
                    model = url,
                    contentDescription = "Sugerencia imagen",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

