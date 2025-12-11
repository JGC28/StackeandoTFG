package com.example.stackeandotfg.ui.recipes

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.stackeandotfg.data.model.RecipeDetail
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipesScreen(
    viewModel: RecipesViewModel = viewModel(),
    onBack: (() -> Unit)? = null
) {
    // Fallback elegante al back del sistema si no se proporciona onBack
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val handleBack: () -> Unit = onBack ?: { backDispatcher?.onBackPressed() }

    val state by viewModel.state.collectAsState()
    val scope = rememberCoroutineScope()

    var selectedRecipe by remember { mutableStateOf<RecipeDetail?>(null) }
    var loadingDetail by remember { mutableStateOf(false) }

    // Navegación interna a detalle
    selectedRecipe?.let { recipe ->
        RecipeDetailScreen(
            recipe = recipe,
            onBack = { selectedRecipe = null }
        )
        return
    }

    val gradient = Brush.verticalGradient(
        listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.07f),
            MaterialTheme.colorScheme.background
        )
    )

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                navigationIcon = {
                    IconButton(onClick = handleBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver atrás"
                        )
                    }
                },
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.RestaurantMenu, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Recetas", fontWeight = FontWeight.SemiBold)
                        }
                        Text(
                            text = "Inspiración rápida con estilo",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.refreshFeatured() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Otra receta")
                    }
                }
            )
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(gradient)
        ) {

            AnimatedVisibility(visible = state.error != null) {
                state.error?.let { msg ->
                    ErrorInlineBanner(
                        text = msg,
                        onDismiss = { viewModel.clearError() }
                    )
                }
            }

            // ✅ ahora pasamos nombre localizable
            RecipesHeroHeader(
                featuredName = state.featured?.displayNameEs()
            )

            SearchBarRecipesPro(
                query = state.query,
                onQueryChange = viewModel::onQueryChange,
                onSearch = viewModel::search
            )

            CategoriesRowPro(
                categories = state.categories,
                selected = state.selectedCategory,
                onSelect = viewModel::selectCategory
            )

            AreasRowPro(
                areas = state.areas,
                selected = state.selectedArea,
                onSelect = viewModel::selectArea
            )

            Spacer(Modifier.height(6.dp))

            state.featured?.let { meal ->
                FeaturedMealCardPro(
                    meal = meal,
                    onClick = {
                        loadingDetail = true
                        scope.launch {
                            val rd = viewModel.getRecipeDetail(meal.idMeal)
                            loadingDetail = false
                            if (rd != null) selectedRecipe = rd
                        }
                    }
                )
            }

            if (state.loading) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .clip(RoundedCornerShape(50))
                )
            }

            if (!state.loading && state.meals.isEmpty()) {
                EmptyRecipesStatePro(
                    title = "No hay resultados",
                    subtitle = if (state.query.isBlank())
                        "Prueba otra categoría o selecciona un país/región."
                    else
                        "No se han encontrado recetas con esa búsqueda."
                )
            } else {
                MealsGridPro(
                    meals = state.meals,
                    onClick = { short ->
                        loadingDetail = true
                        scope.launch {
                            val rd = viewModel.getRecipeDetail(short.idMeal)
                            loadingDetail = false
                            if (rd != null) {
                                selectedRecipe = rd
                            }
                        }
                    }
                )
            }
        }
    }

    if (loadingDetail) {
        LoadingMealDialogPro(onDismiss = { loadingDetail = false })
    }
}

// -------------------- HERO --------------------

@Composable
private fun RecipesHeroHeader(
    featuredName: String?
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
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
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Cocina con lo que tienes",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "Encuentra recetas por categoría, país o por nombre. Ideas rápidas, visuales y fáciles.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
                )
                featuredName?.let {
                    Spacer(Modifier.height(4.dp))
                    AssistChip(
                        onClick = {},
                        label = {
                            Text(
                                text = "Destacada hoy: $it",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }
        }
    }
}

// -------------------- ERROR BANNER --------------------

@Composable
private fun ErrorInlineBanner(
    text: String,
    onDismiss: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.RestaurantMenu,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
            Text(
                text = text,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    }
}

// -------------------- SEARCH PRO --------------------

@Composable
private fun SearchBarRecipesPro(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Buscar receta por nombre...") },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null)
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )

            Button(
                onClick = onSearch,
                enabled = query.trim().isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text("Buscar")
            }
        }
    }
}

// -------------------- CATEGORIES PRO --------------------

@Composable
private fun CategoriesRowPro(
    categories: List<MealCategory>,
    selected: MealCategory?,
    onSelect: (MealCategory) -> Unit
) {
    if (categories.isEmpty()) return

    LazyRow(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(categories, key = { it.idCategory }) { cat ->
            val isSel = selected?.idCategory == cat.idCategory

            FilterChip(
                selected = isSel,
                onClick = { onSelect(cat) },
                label = {
                    Text(
                        text = cat.displayNameEs(),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            )
        }
    }
}

// -------------------- AREAS PRO --------------------

@Composable
private fun AreasRowPro(
    areas: List<MealArea>,
    selected: MealArea?,
    onSelect: (MealArea?) -> Unit
) {
    if (areas.isEmpty()) return

    val allSelected = selected == null

    LazyRow(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "areas_all") {
            FilterChip(
                selected = allSelected,
                onClick = { onSelect(null) },
                label = {
                    Text("Todos los países", style = MaterialTheme.typography.labelMedium)
                }
            )
        }

        items(areas, key = { it.name }) { area ->
            val isSel = selected?.name == area.name

            FilterChip(
                selected = isSel,
                onClick = { onSelect(area) },
                label = {
                    Text(
                        text = area.displayNameEs(),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            )
        }
    }
}

// -------------------- FEATURED PRO --------------------

@Composable
private fun FeaturedMealCardPro(
    meal: MealDetail,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AsyncImage(
                    model = meal.thumb,
                    contentDescription = meal.displayNameEs(),
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(18.dp)),
                    contentScale = ContentScale.Crop
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Receta destacada",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = meal.displayNameEs(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(6.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        meal.categoryEs()?.let {
                            AssistChip(onClick = {}, label = { Text(it) })
                        }
                        meal.areaEs()?.let {
                            AssistChip(onClick = {}, label = { Text(it) })
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    Text(
                        text = "Ver receta completa",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// -------------------- GRID PRO --------------------

@Composable
private fun MealsGridPro(
    meals: List<MealShort>,
    onClick: (MealShort) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 165.dp),
        contentPadding = PaddingValues(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(meals, key = { it.idMeal }) { meal ->
            MealCardPro(meal = meal, onClick = { onClick(meal) })
        }
    }
}

@Composable
private fun MealCardPro(
    meal: MealShort,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(3.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box {
                AsyncImage(
                    model = meal.thumb,
                    contentDescription = meal.displayNameEs(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp),
                    contentScale = ContentScale.Crop
                )

                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.0f),
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.18f)
                                )
                            )
                        )
                )
            }

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = meal.displayNameEs(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Ver receta",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

// -------------------- EMPTY STATE PRO --------------------

@Composable
private fun EmptyRecipesStatePro(
    title: String,
    subtitle: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.RestaurantMenu,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// -------------------- LOADING DIALOG PRO --------------------

@Composable
private fun LoadingMealDialogPro(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cargando receta") },
        text = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    "Preparando ingredientes...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {}
    )
}
