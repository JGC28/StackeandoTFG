package com.example.stackeandotfg.ui.recipes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.stackeandotfg.data.model.RecipeDetail
import com.example.stackeandotfg.data.model.RecipeIngredient
import com.example.stackeandotfg.ui.components.CrossfadeSection
import com.example.stackeandotfg.ui.components.InfoBanner
import com.example.stackeandotfg.ui.components.StackBackground

private enum class RecipeDetailSection { INGREDIENTS, INSTRUCTIONS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeDetailScreen(
    recipe: RecipeDetail,
    onBack: () -> Unit,
    viewModel: RecipeDetailViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(recipe.id) {
        viewModel.setRecipe(recipe)
    }

    val current = state.recipe ?: recipe
    var section by remember(current.id) { mutableStateOf(RecipeDetailSection.INGREDIENTS) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        current.title,
                        maxLines = 1
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                }
            )
        }
    ) { padding ->

        StackBackground(
            modifier = Modifier.padding(padding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                state.error?.let {
                    InfoBanner(
                        text = it,
                        isError = true,
                        onDismiss = viewModel::clearMessages
                    )
                }
                state.info?.let {
                    InfoBanner(
                        text = it,
                        isError = false,
                        onDismiss = viewModel::clearMessages
                    )
                }

                if (state.listsLoading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                if (!current.imageUrl.isNullOrBlank()) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        elevation = CardDefaults.cardElevation(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AsyncImage(
                            model = current.imageUrl,
                            contentDescription = current.title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentScale = ContentScale.Crop
                        )
                    }
                }

                // Tabs estilizadas
                TabRow(
                    selectedTabIndex = if (section == RecipeDetailSection.INGREDIENTS) 0 else 1,
                    modifier = Modifier.fillMaxWidth(),
                    divider = {}
                ) {
                    Tab(
                        selected = section == RecipeDetailSection.INGREDIENTS,
                        onClick = { section = RecipeDetailSection.INGREDIENTS },
                        text = { Text("Ingredientes") },
                        icon = { Icon(Icons.AutoMirrored.Filled.ListAlt, contentDescription = null) }
                    )
                    Tab(
                        selected = section == RecipeDetailSection.INSTRUCTIONS,
                        onClick = { section = RecipeDetailSection.INSTRUCTIONS },
                        text = { Text("Instrucciones") },
                        icon = { Icon(Icons.AutoMirrored.Filled.Article, contentDescription = null) }
                    )
                }

                CrossfadeSection(
                    key = section,
                    modifier = Modifier.weight(1f)
                ) {
                    when (section) {
                        RecipeDetailSection.INGREDIENTS -> {
                            IngredientsSection(
                                ingredients = current.ingredients,
                                onAddToList = { ing -> viewModel.openAddIngredientToList(ing) },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        RecipeDetailSection.INSTRUCTIONS -> {
                            InstructionsSection(
                                instructions = current.instructions,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                if (state.loading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }

    if (state.showListPicker) {
        IngredientAddToListDialog(
            lists = state.lists,
            onDismiss = viewModel::dismissListPicker,
            onConfirm = viewModel::confirmAddIngredientToList
        )
    }
}

@Composable
private fun IngredientsSection(
    ingredients: List<RecipeIngredient>,
    onAddToList: (RecipeIngredient) -> Unit,
    modifier: Modifier = Modifier
) {
    if (ingredients.isEmpty()) {
        Text(
            text = "No hay ingredientes disponibles para esta receta.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier
        )
        return
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
    ) {
        items(ingredients, key = { it.name }) { ing ->
            IngredientCard(
                ingredient = ing,
                onAddToList = { onAddToList(ing) }
            )
        }
    }
}

@Composable
private fun InstructionsSection(
    instructions: String?,
    modifier: Modifier = Modifier
) {
    val scroll = rememberScrollState()

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = modifier
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(scroll)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Instrucciones",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = instructions?.takeIf { it.isNotBlank() }
                    ?: "No hay instrucciones disponibles para esta receta.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun IngredientCard(
    ingredient: RecipeIngredient,
    onAddToList: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!ingredient.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = ingredient.imageUrl,
                    contentDescription = ingredient.name,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = ingredient.name.take(1).uppercase(),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = ingredient.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Cantidad: ${ingredient.quantity} ${ingredient.unit}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedButton(onClick = onAddToList) {
                Icon(Icons.AutoMirrored.Filled.ListAlt, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("A lista")
            }
        }
    }
}
