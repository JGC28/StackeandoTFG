package com.example.stackeandotfg.ui.shoppinglist

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.stackeandotfg.data.model.ShoppingList
import com.example.stackeandotfg.data.model.ShoppingListItem
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

// ---------------- SHARE HELPERS ----------------

private fun buildShoppingListShareText(
    listName: String,
    items: List<ShoppingListItem>,
    totalPrice: Double?,
    listPhotoUrl: String?
): String {
    val sb = StringBuilder()
    sb.append("🛒 Lista de la compra: ").append(listName).append("\n\n")

    listPhotoUrl?.takeIf { it.isNotBlank() }?.let {
        sb.append("🖼️ Foto de la lista: ").append(it).append("\n\n")
    }

    val pending = items.filter { !it.checked }
    val bought = items.filter { it.checked }

    if (pending.isNotEmpty()) {
        sb.append("✅ Pendientes:\n")
        pending.forEach { i ->
            sb.append("• ${i.name} - ${i.quantity} ${i.unit}\n")
        }
        sb.append("\n")
    }

    if (bought.isNotEmpty()) {
        sb.append("🧾 Comprados:\n")
        bought.forEach { i ->
            sb.append("• ${i.name} - ${i.quantity} ${i.unit}\n")
        }
        sb.append("\n")
    }

    totalPrice?.let {
        sb.append("💰 Total: ").append(String.format("%.2f", it)).append(" €\n")
    }

    sb.append("\nHecha con Stackeando ✅")
    return sb.toString()
}

private fun shareShoppingList(
    context: Context,
    listName: String,
    items: List<ShoppingListItem>,
    totalPrice: Double?,
    listPhotoUrl: String?
) {
    val text = buildShoppingListShareText(listName, items, totalPrice, listPhotoUrl)

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
        putExtra(Intent.EXTRA_SUBJECT, "Lista de la compra: $listName")
    }

    context.startActivity(Intent.createChooser(intent, "Compartir lista"))
}

// ---------------- SCREEN ----------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingListScreen(
    onGoScanner: () -> Unit,
    viewModel: ShoppingListViewModel = viewModel(),
    onBack: (() -> Unit)? = null
) {
    // ✅ NUEVO: fallback al back del sistema si no pasas onBack
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val handleBack: () -> Unit = onBack ?: { backDispatcher?.onBackPressed() }

    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    var showNewListDialog by remember { mutableStateOf(false) }
    var showAddItemDialog by remember { mutableStateOf(false) }
    var showCloseListDialog by remember { mutableStateOf(false) }

    val selectedList = state.selectedList
    val lists = state.lists
    val items = state.items

    val mainGradient = Brush.verticalGradient(
        listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.07f),
            MaterialTheme.colorScheme.background
        )
    )

    val topGlow = Brush.radialGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
            MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f),
            MaterialTheme.colorScheme.background.copy(alpha = 0f)
        )
    )

    // ✅ Foto lista: launcher global para editar foto cuando estás dentro
    val auth = remember { FirebaseAuth.getInstance() }
    val storage = remember { FirebaseStorage.getInstance() }
    val scope = rememberCoroutineScope()
    var uploadingListPhoto by remember { mutableStateOf(false) }

    val currentSelectedList by rememberUpdatedState(selectedList)

    val listPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        val user = auth.currentUser
        val list = currentSelectedList
        if (uri != null && user != null && list != null) {
            scope.launch {
                try {
                    uploadingListPhoto = true
                    val ref = storage.reference
                        .child("shoppingListCovers/${user.uid}/${list.id}.jpg")

                    ref.putFile(uri).await()
                    val download = ref.downloadUrl.await().toString()

                    viewModel.updateListPhoto(list.id, download)
                } catch (e: Exception) {
                    Toast.makeText(
                        context,
                        e.localizedMessage ?: "Error al subir imagen de lista",
                        Toast.LENGTH_SHORT
                    ).show()
                } finally {
                    uploadingListPhoto = false
                }
            }
        }
    }

    Scaffold(
        topBar = {
            if (selectedList == null) {
                CenterAlignedTopAppBar(
                    // ✅ NUEVO: flecha back para salir de la pantalla principal
                    navigationIcon = {
                        IconButton(onClick = handleBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Volver"
                            )
                        }
                    },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                            ) {
                                Box(
                                    modifier = Modifier.size(28.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ListAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Listas de la compra", fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "Organiza, marca y cierra tu compra",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                )
            } else {
                val isClosed = selectedList.isClosed
                val canShare = selectedList.totalPrice != null && isClosed

                CenterAlignedTopAppBar(
                    title = {
                        // ✅ Cabecera con foto de lista
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!selectedList.photoUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = selectedList.photoUrl,
                                        contentDescription = "Foto lista",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.ShoppingCart,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.Start) {
                                Text(selectedList.name, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = if (isClosed) "Lista cerrada" else "Lista en curso",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        // ✅ Mantiene tu back interno a "mis listas"
                        IconButton(onClick = {
                            viewModel.clearSelectedList()
                            viewModel.clearItemImageSuggestions()
                        }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Volver"
                            )
                        }
                    },
                    actions = {
                        // ✅ Editar foto de lista
                        IconButton(
                            onClick = {
                                if (!uploadingListPhoto) {
                                    listPhotoPickerLauncher.launch("image/*")
                                }
                            }
                        ) {
                            if (uploadingListPhoto) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.PhotoCamera,
                                    contentDescription = "Cambiar foto de lista"
                                )
                            }
                        }

                        IconButton(onClick = { viewModel.toggleFavoriteList(selectedList) }) {
                            Icon(
                                imageVector = if (selectedList.isFavorite)
                                    Icons.Filled.Favorite
                                else
                                    Icons.Filled.FavoriteBorder,
                                contentDescription = "Favorito",
                                tint = if (selectedList.isFavorite)
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(onClick = {
                            if (canShare) {
                                shareShoppingList(
                                    context = context,
                                    listName = selectedList.name,
                                    items = items,
                                    totalPrice = selectedList.totalPrice,
                                    listPhotoUrl = selectedList.photoUrl
                                )
                            }
                        }) {
                            Icon(
                                Icons.Filled.Share,
                                contentDescription = "Compartir",
                                tint = if (canShare)
                                    MaterialTheme.colorScheme.onSurface
                                else
                                    MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (!isClosed) {
                            IconButton(onClick = { showCloseListDialog = true }) {
                                Icon(
                                    Icons.Filled.Lock,
                                    contentDescription = "Cerrar lista"
                                )
                            }
                        }
                    }
                )
            }
        },
        floatingActionButton = {
            if (selectedList == null) {
                ExtendedFloatingActionButton(
                    onClick = { showNewListDialog = true },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Nueva lista") }
                )
            } else {
                if (!selectedList.isClosed) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            viewModel.clearItemImageSuggestions()
                            showAddItemDialog = true
                        },
                        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                        text = { Text("Añadir producto") }
                    )
                }
            }
        }
    ) { padding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(mainGradient)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(topGlow)
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                if (state.loading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) { CircularProgressIndicator() }
                    return@Column
                }

                AnimatedVisibility(visible = state.error != null) {
                    state.error?.let {
                        InfoBannerSimple(
                            text = it,
                            isError = true
                        ) { viewModel.clearMessages() }
                    }
                }

                AnimatedVisibility(visible = state.infoMessage != null) {
                    state.infoMessage?.let {
                        InfoBannerSimple(
                            text = it,
                            isError = false
                        ) { viewModel.clearMessages() }
                    }
                }

                if (selectedList == null) {
                    ListsHeroHeader()
                    ListsQuickTipsRow()

                    if (lists.isEmpty()) {
                        EmptyListsState()
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(lists, key = { it.id }) { list ->
                                ShoppingListCard(
                                    list = list,
                                    onClick = { viewModel.selectList(list) },
                                    onDelete = { viewModel.deleteList(list) },
                                    onToggleFav = { viewModel.toggleFavoriteList(list) }
                                )
                            }
                        }
                    }

                } else {
                    val canEdit = !selectedList.isClosed
                    val checkedCount = items.count { it.checked }
                    val totalCount = items.size

                    ListHeroStatusCard(
                        list = selectedList,
                        checkedCount = checkedCount,
                        totalCount = totalCount
                    )

                    if (items.isEmpty()) {
                        EmptyItemsState(
                            canEdit = canEdit,
                            onAdd = { if (canEdit) showAddItemDialog = true }
                        )
                    } else {
                        ProgressCard(checkedCount, totalCount)

                        selectedList.totalPrice?.let { total ->
                            if (selectedList.isClosed) {
                                ClosedPriceBanner(total)
                            }
                        }

                        Spacer(Modifier.height(2.dp))

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(items, key = { it.id }) { item ->
                                ShoppingListItemCard(
                                    item = item,
                                    canEdit = canEdit,
                                    onCheckedChange = { checked ->
                                        if (canEdit) viewModel.toggleItemChecked(item, checked)
                                    },
                                    onDelete = {
                                        if (canEdit) viewModel.deleteItem(item)
                                    },
                                    onAddToPantry = {
                                        if (canEdit) viewModel.addItemToPantry(item)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // ---------------- DIALOGS ----------------

    if (showNewListDialog) {
        NewShoppingListDialog(
            onDismiss = { showNewListDialog = false },
            onCreate = { name, listPhotoUrl ->
                if (name.isBlank()) {
                    Toast.makeText(context, "Nombre vacío", Toast.LENGTH_SHORT).show()
                } else {
                    viewModel.createList(name, listPhotoUrl)
                    showNewListDialog = false
                }
            }
        )
    }

    if (showAddItemDialog && selectedList != null && !selectedList.isClosed) {
        ShoppingListItemDialog(
            listId = selectedList.id,
            suggestedImages = state.suggestedItemImages,
            suggestionsLoading = state.itemSuggestionsLoading,
            onNameForSuggestions = viewModel::onItemNameForImageSuggestions,
            onRefreshSuggestions = viewModel::refreshItemImageSuggestions,
            onDismiss = {
                showAddItemDialog = false
                viewModel.clearItemImageSuggestions()
            },
            onScanBarcode = {
                showAddItemDialog = false
                viewModel.clearItemImageSuggestions()
                onGoScanner()
            },
            onSaved = { item ->
                viewModel.saveItem(item)
                showAddItemDialog = false
                viewModel.clearItemImageSuggestions()
            }
        )
    }

    if (showCloseListDialog && selectedList != null && !selectedList.isClosed) {
        CloseListPriceDialog(
            onDismiss = { showCloseListDialog = false },
            onConfirm = { price ->
                viewModel.closeSelectedList(price)
                showCloseListDialog = false
            }
        )
    }
}

// ---------------- SMALL UI ----------------

@Composable
private fun InfoBannerSimple(
    text: String,
    isError: Boolean,
    onDismiss: () -> Unit
) {
    Surface(
        color = if (isError)
            MaterialTheme.colorScheme.error.copy(alpha = 0.08f)
        else
            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isError) Icons.Filled.ErrorOutline else Icons.Filled.CheckCircleOutline,
                contentDescription = null,
                tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
            Text(
                text,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
            TextButton(onClick = onDismiss) { Text("OK") }
        }
    }
}

@Composable
private fun ListsHeroHeader() {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(8.dp),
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
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Organiza tus compras",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "Crea listas para casa, semana o eventos. Marca productos y cierra la compra con total.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun ListsQuickTipsRow() {
    val tips = listOf("Semana", "Casa", "Evento", "Ahorro")

    LazyRow(
        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(tips, key = { it }) { t ->
            AssistChip(
                onClick = {},
                label = { Text(t, fontWeight = FontWeight.Medium) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
        }
    }
}

@Composable
private fun EmptyListsState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(70.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.ShoppingCart,
                    contentDescription = null,
                    modifier = Modifier.size(34.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                "No tienes listas todavía",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "Crea tu primera lista para empezar con un flujo más rápido y ordenado.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyItemsState(
    canEdit: Boolean,
    onAdd: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.ShoppingCart,
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    "La lista está vacía",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Añade productos manualmente o usa el escáner para llenar la lista en segundos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (canEdit) {
                    OutlinedButton(onClick = onAdd) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Añadir primer producto")
                    }
                }
            }
        }
    }
}

// -------------------------------------------
// HERO / PROGRESO / CARDS / ITEMS
// -------------------------------------------

@Composable
private fun ListHeroStatusCard(
    list: ShoppingList,
    checkedCount: Int,
    totalCount: Int
) {
    val isClosed = list.isClosed
    val progress = if (totalCount == 0) 0f else checkedCount.toFloat() / totalCount.toFloat()

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isClosed)
                MaterialTheme.colorScheme.secondaryContainer
            else
                MaterialTheme.colorScheme.primaryContainer
        ),
        elevation = CardDefaults.cardElevation(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(
                            if (isClosed) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.22f)
                    ) {
                        Box(
                            modifier = Modifier.size(34.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isClosed) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                contentDescription = null,
                                tint = if (isClosed)
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                else
                                    MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Column(Modifier.weight(1f)) {
                        Text(
                            text = list.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isClosed)
                                MaterialTheme.colorScheme.onSecondaryContainer
                            else
                                MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = if (isClosed) "Compra finalizada" else "Compra en curso",
                            style = MaterialTheme.typography.bodySmall,
                            color = (if (isClosed)
                                MaterialTheme.colorScheme.onSecondaryContainer
                            else
                                MaterialTheme.colorScheme.onPrimaryContainer).copy(alpha = 0.85f)
                        )
                    }

                    if (list.totalPrice != null && isClosed) {
                        AssistChip(
                            onClick = {},
                            label = { Text("${String.format("%.2f", list.totalPrice)} €") }
                        )
                    }
                }

                Text(
                    text = "$checkedCount de $totalCount productos marcados",
                    style = MaterialTheme.typography.bodySmall,
                    color = (if (isClosed)
                        MaterialTheme.colorScheme.onSecondaryContainer
                    else
                        MaterialTheme.colorScheme.onPrimaryContainer).copy(alpha = 0.85f)
                )

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.25f)
                )
            }
        }
    }
}

@Composable
private fun ClosedPriceBanner(total: Double) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Compra finalizada",
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Text(
                "Total: ${String.format("%.2f", total)} €",
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun ProgressCard(checkedCount: Int, totalCount: Int) {
    val progress = if (totalCount == 0) 0f else checkedCount.toFloat() / totalCount.toFloat()

    Surface(
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircleOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Progreso de la lista",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "$checkedCount de $totalCount productos marcados",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * ✅ Card lista con foto
 */
@Composable
private fun ShoppingListCard(
    list: ShoppingList,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onToggleFav: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val avatarBrush = Brush.linearGradient(
                listOf(
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.secondaryContainer
                )
            )

            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(avatarBrush),
                contentAlignment = Alignment.Center
            ) {
                if (!list.photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = list.photoUrl,
                        contentDescription = "Foto lista",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = list.name.trim().take(2).uppercase(),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        list.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (list.isClosed) {
                        Spacer(Modifier.width(8.dp))
                        AssistChip(
                            onClick = {},
                            label = { Text("Cerrada") }
                        )
                    }
                    if (list.isFavorite) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                list.totalPrice?.let {
                    Text(
                        "Total: ${String.format("%.2f", it)} €",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(onClick = onToggleFav) {
                Icon(
                    imageVector = if (list.isFavorite)
                        Icons.Filled.Favorite
                    else
                        Icons.Filled.FavoriteBorder,
                    contentDescription = "Favorito",
                    tint = if (list.isFavorite)
                        MaterialTheme.colorScheme.primary
                    else
                        MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Eliminar lista",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun ShoppingListItemCard(
    item: ShoppingListItem,
    canEdit: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onAddToPantry: () -> Unit
) {
    val bg = if (item.checked)
        MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
    else
        MaterialTheme.colorScheme.surface

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Checkbox(
                checked = item.checked,
                onCheckedChange = { if (canEdit) onCheckedChange(it) },
                enabled = canEdit
            )

            if (item.photoUrl != null) {
                AsyncImage(
                    model = item.photoUrl,
                    contentDescription = item.name,
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(12.dp))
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
                        text = item.name.trim().take(1).uppercase(),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        item.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (item.checked) {
                        Spacer(Modifier.width(6.dp))
                        AssistChip(
                            onClick = {},
                            label = { Text("Hecho") }
                        )
                    }
                }

                Text(
                    "Cantidad: ${item.quantity} ${item.unit}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                item.notes?.takeIf { it.isNotBlank() }?.let {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.StickyNote2,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            it,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (canEdit) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    IconButton(onClick = onAddToPantry) {
                        Icon(
                            imageVector = Icons.Filled.Inventory2,
                            contentDescription = "Añadir a despensa",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(onClick = onDelete) {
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
}

/**
 * Dialog añadir item manual con foto opcional (Storage) + sugerencias
 */
@Composable
private fun ShoppingListItemDialog(
    listId: String,
    suggestedImages: List<String>,
    suggestionsLoading: Boolean,
    onNameForSuggestions: (String) -> Unit,
    onRefreshSuggestions: (String) -> Unit,
    onDismiss: () -> Unit,
    onScanBarcode: () -> Unit,
    onSaved: (ShoppingListItem) -> Unit
) {
    val auth = FirebaseAuth.getInstance()
    val storage = remember { FirebaseStorage.getInstance() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var name by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("1") }
    var unit by remember { mutableStateOf("uds") }
    var notes by remember { mutableStateOf("") }

    var photoUrl by remember { mutableStateOf<String?>(null) }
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
                        .child("shoppingImages/${user.uid}/${System.currentTimeMillis()}.jpg")

                    ref.putFile(uri).await()
                    val downloadUrl = ref.downloadUrl.await()
                    photoUrl = downloadUrl.toString()

                    Toast.makeText(context, "Imagen subida correctamente", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(
                        context,
                        e.localizedMessage ?: "Error al subir la imagen",
                        Toast.LENGTH_SHORT
                    ).show()
                } finally {
                    uploading = false
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Añadir producto a la lista") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface),
                                contentAlignment = Alignment.Center
                            ) {
                                if (photoUrl != null) {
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
                                    "Foto del producto",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "Opcional para reconocerlo rápido.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            OutlinedButton(
                                onClick = { imagePickerLauncher.launch("image/*") },
                                enabled = !uploading
                            ) {
                                if (uploading) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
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

                HorizontalDivider()

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del producto") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qty,
                        onValueChange = { qty = it },
                        label = { Text("Cantidad") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unidad") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notas (opcional)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onScanBarcode,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.QrCodeScanner, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Escanear")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val quantity = qty.replace(",", ".").toDoubleOrNull() ?: 1.0
                    val item = ShoppingListItem(
                        listId = listId,
                        name = name.trim(),
                        quantity = quantity,
                        unit = unit.ifBlank { "uds" },
                        notes = notes.ifBlank { null },
                        photoUrl = photoUrl
                    )
                    onSaved(item)
                },
                enabled = name.isNotBlank()
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

/**
 * Crear lista con foto opcional
 */
@Composable
private fun NewShoppingListDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String?) -> Unit
) {
    val auth = remember { FirebaseAuth.getInstance() }
    val storage = remember { FirebaseStorage.getInstance() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var name by remember { mutableStateOf("") }

    var photoUrl by remember { mutableStateOf<String?>(null) }
    var uploading by remember { mutableStateOf(false) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        val user = auth.currentUser
        if (uri != null && user != null) {
            scope.launch {
                try {
                    uploading = true
                    val ref = storage.reference
                        .child("shoppingListCovers/${user.uid}/${System.currentTimeMillis()}.jpg")

                    ref.putFile(uri).await()
                    val download = ref.downloadUrl.await()
                    photoUrl = download.toString()

                    Toast.makeText(context, "Imagen de lista subida", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(
                        context,
                        e.localizedMessage ?: "Error al subir imagen",
                        Toast.LENGTH_SHORT
                    ).show()
                } finally {
                    uploading = false
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva lista de la compra") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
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
                        if (!photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = photoUrl,
                                contentDescription = "Foto lista",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.PhotoCamera,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Column(Modifier.weight(1f)) {
                        Text(
                            "Foto de la lista",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Opcional. Útil para identificar rápido.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedButton(
                        onClick = { imagePickerLauncher.launch("image/*") },
                        enabled = !uploading
                    ) {
                        if (uploading) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        } else {
                            Text("Subir")
                        }
                    }
                }

                Text(
                    "Ejemplo: \"Casa\", \"Semana\", \"Cumpleaños\"...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre de la lista") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name.trim(), photoUrl) },
                enabled = name.isNotBlank() && !uploading
            ) { Text("Crear") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun CloseListPriceDialog(
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var priceText by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cerrar lista") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Introduce el precio total para finalizar la lista.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it; showError = false },
                    label = { Text("Total (€)") },
                    singleLine = true,
                    isError = showError,
                    modifier = Modifier.fillMaxWidth()
                )
                if (showError) {
                    Text(
                        "Introduce un número válido.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = priceText.replace(",", ".").toDoubleOrNull()
                    if (value == null || value < 0.0) {
                        showError = true
                    } else {
                        onConfirm(value)
                    }
                }
            ) { Text("Cerrar lista") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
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
