package com.example.stackeandotfg.ui.scanner

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageProxy
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

@androidx.annotation.OptIn(ExperimentalGetImage::class)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraBarcodeScannerScreen(
    onBarcodeDetected: (String) -> Unit,
    onBack: () -> Unit,
    viewModel: ScannerViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by viewModel.state.collectAsState()
    val scrollState = rememberScrollState()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Cuando el producto existe y tenemos lastCode, devolvemos callback externo
    LaunchedEffect(state.productInfo, state.lastCode) {
        if (state.productInfo?.found == true && !state.lastCode.isNullOrBlank()) {
            onBarcodeDetected(state.lastCode!!)
        }
    }

    val cameraController = remember {
        LifecycleCameraController(context).apply {
            setCameraSelector(CameraSelector.DEFAULT_BACK_CAMERA)
        }
    }

    val barcodeScanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E,
                Barcode.FORMAT_QR_CODE
            )
            .build()
        BarcodeScanning.getClient(options)
    }

    LaunchedEffect(lifecycleOwner, hasCameraPermission) {
        if (hasCameraPermission) {
            cameraController.bindToLifecycle(lifecycleOwner)
        }
    }

    DisposableEffect(hasCameraPermission) {
        if (!hasCameraPermission) {
            onDispose { }
        } else {
            val executor = Executors.newSingleThreadExecutor()

            cameraController.setImageAnalysisAnalyzer(executor) { imageProxy: ImageProxy ->
                val mediaImage = imageProxy.image
                if (mediaImage != null) {
                    val image = InputImage.fromMediaImage(
                        mediaImage,
                        imageProxy.imageInfo.rotationDegrees
                    )

                    barcodeScanner
                        .process(image)
                        .addOnSuccessListener { barcodes ->
                            val value = barcodes.firstOrNull()?.rawValue
                            if (!value.isNullOrBlank() && value != state.lastCode) {
                                viewModel.onCodeScanned(value)
                            }
                        }
                        .addOnCompleteListener { imageProxy.close() }
                } else {
                    imageProxy.close()
                }
            }

            onDispose {
                cameraController.clearImageAnalysisAnalyzer()
                executor.shutdown()
            }
        }
    }

    val gradient = Brush.verticalGradient(
        listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
            MaterialTheme.colorScheme.background
        )
    )

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.QrCodeScanner, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Escanear código", fontWeight = FontWeight.SemiBold)
                        }
                        Text(
                            text = "Rápido, limpio y sin esfuerzo",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { innerPadding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(gradient)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

                // ---------------- BANNERS ----------------
                AnimatedVisibility(visible = state.error != null) {
                    state.error?.let { msg ->
                        BannerMessage(
                            text = msg,
                            isError = !msg.startsWith("✅"),
                            onDismiss = { viewModel.discardProduct() }
                        )
                    }
                }

                AnimatedVisibility(visible = state.listsError != null) {
                    state.listsError?.let { msg ->
                        BannerMessage(
                            text = msg,
                            isError = true,
                            onDismiss = { /* solo visual */ }
                        )
                    }
                }

                // ---------------- HERO TIP ----------------
                ScannerHeroTip()

                // ---------------- CAMERA CARD ----------------
                CameraSectionCard(
                    hasCameraPermission = hasCameraPermission,
                    onRequestPermission = {
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            PreviewView(ctx).apply { controller = cameraController }
                        }
                    )

                    // Overlay pro
                    ScannerOverlayPro()
                }

                // ---------------- QUICK HELP ----------------
                HelpHintCard(
                    lastCode = state.lastCode
                )

                // ---------------- LOADING PRODUCT ----------------
                if (state.loadingProduct) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                // ---------------- MANUAL INPUT SECTION ----------------
                ManualEntryCard(
                    manualCode = state.manualCode,
                    enabled = !state.loadingProduct,
                    onManualChange = viewModel::onManualCodeChange,
                    onSearch = viewModel::onSearchManualCode
                )

                // ---------------- RESULT CARD ----------------
                state.productInfo?.let { info ->
                    ProductResultCardVm(
                        info = info,
                        currentCode = (state.lastCode ?: state.manualCode).trim(),
                        saving = state.saving,
                        lists = state.lists,
                        listsLoading = state.listsLoading,
                        selectedList = state.selectedList,
                        onSelectList = viewModel::selectList,
                        onClear = viewModel::discardProduct,
                        onSavePantry = viewModel::saveCurrentProductToPantry,
                        onSaveToList = viewModel::saveCurrentProductToSelectedList,
                        onEnsureLists = viewModel::ensureListsLoaded
                    )
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

// ----------------------------------
// HERO TIP
// ----------------------------------

@Composable
private fun ScannerHeroTip() {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        elevation = CardDefaults.cardElevation(4.dp),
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
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.QrCodeScanner,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Column(Modifier.weight(1f)) {
                    Text(
                        "Escaneo inteligente",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        "Detecta automáticamente y te sugiere guardarlo en despensa o lista.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
                    )
                }
            }
        }
    }
}

// ----------------------------------
// CAMERA CARD PREMIUM
// ----------------------------------

@Composable
private fun CameraSectionCard(
    hasCameraPermission: Boolean,
    onRequestPermission: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(290.dp)
    ) {
        Box(Modifier.fillMaxSize()) {
            if (hasCameraPermission) {
                content()
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(18.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoCamera,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        Text(
                            text = "Permiso de cámara necesario",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Activa permisos para escanear productos de forma instantánea.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = onRequestPermission) {
                            Text("Conceder permiso")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Overlay moderno con esquinas tipo scanner.
 */
@Composable
private fun ScannerOverlayPro() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp)
    ) {
        val frameShape = RoundedCornerShape(20.dp)

        // Marco principal suave
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(160.dp)
                .clip(frameShape)
                .border(
                    width = 1.5.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                    shape = frameShape
                )
        )

        // Esquinas más marcadas (look pro)
        ScannerCornerMarkers(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(160.dp)
        )

        // Brillo ligero interior
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(160.dp)
                .clip(frameShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

/**
 * Dibuja 4 bloques suaves a modo de esquinas.
 * Sin Canvas para mantenerlo simple y compatible.
 */
@Composable
private fun ScannerCornerMarkers(modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        val cornerSize = 22.dp
        val stroke = 2.dp
        val color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        val shape = RoundedCornerShape(6.dp)

        // Top Start
        Box(
            modifier = Modifier
                .size(cornerSize)
                .align(Alignment.TopStart)
                .border(stroke, color, shape)
        )
        // Top End
        Box(
            modifier = Modifier
                .size(cornerSize)
                .align(Alignment.TopEnd)
                .border(stroke, color, shape)
        )
        // Bottom Start
        Box(
            modifier = Modifier
                .size(cornerSize)
                .align(Alignment.BottomStart)
                .border(stroke, color, shape)
        )
        // Bottom End
        Box(
            modifier = Modifier
                .size(cornerSize)
                .align(Alignment.BottomEnd)
                .border(stroke, color, shape)
        )
    }
}

// ----------------------------------
// HELP CARD PRO
// ----------------------------------

@Composable
private fun HelpHintCard(
    lastCode: String?
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.QrCodeScanner,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            Column(Modifier.weight(1f)) {
                Text(
                    "Escaneo automático",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Alinea el código dentro del marco. Si falla, usa la búsqueda manual.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            lastCode?.takeIf { it.isNotBlank() }?.let {
                AssistChip(
                    onClick = {},
                    label = { Text(it) },
                    leadingIcon = { Icon(Icons.Filled.Tune, contentDescription = null) }
                )
            }
        }
    }
}

// ----------------------------------
// MANUAL ENTRY PRO
// ----------------------------------

@Composable
private fun ManualEntryCard(
    manualCode: String,
    enabled: Boolean,
    onManualChange: (String) -> Unit,
    onSearch: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "Búsqueda manual",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "Ideal si el código está dañado o la luz no ayuda.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = manualCode,
                onValueChange = onManualChange,
                label = { Text("Código de barras") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            Button(
                onClick = onSearch,
                enabled = enabled && manualCode.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Buscar producto") }
        }
    }
}

// ----------------------------------
// BANNER SIMPLE PRO
// ----------------------------------

@Composable
private fun BannerMessage(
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
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError)
                    MaterialTheme.colorScheme.error
                else
                    MaterialTheme.colorScheme.primary
            )
            TextButton(onClick = onDismiss) { Text("OK") }
        }
    }
}

// ----------------------------------
// RESULT CARD (premium)
// ----------------------------------

@Composable
private fun ProductResultCardVm(
    info: OpenFoodProductInfo,
    currentCode: String,
    saving: Boolean,
    lists: List<ShoppingListLite>,
    listsLoading: Boolean,
    selectedList: ShoppingListLite?,
    onSelectList: (ShoppingListLite) -> Unit,
    onClear: () -> Unit,
    onSavePantry: () -> Unit,
    onSaveToList: () -> Unit,
    onEnsureLists: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.QrCodeScanner,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        "Resultado del escaneo",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Código: $currentCode",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Imagen + datos
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!info.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = info.imageUrl,
                        contentDescription = info.name,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Inventory2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = info.name ?: "Producto desconocido",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        info.brand?.takeIf { it.isNotBlank() }?.let {
                            AssistChip(onClick = {}, label = { Text(it) })
                        }
                        info.quantity?.takeIf { it.isNotBlank() }?.let {
                            AssistChip(onClick = {}, label = { Text(it) })
                        }
                    }
                }
            }

            HorizontalDivider()

            // ----------- DESPENSA -----------
            Text(
                "Acción rápida",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )

            Button(
                onClick = onSavePantry,
                enabled = !saving && info.found,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Guardar en despensa") }

            // ----------- LISTAS -----------
            Text(
                "Añadir a lista de la compra",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )

            LaunchedEffect(Unit) { onEnsureLists() }

            if (listsLoading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Text("Cargando listas...", style = MaterialTheme.typography.bodySmall)
                }
            } else if (lists.isEmpty()) {
                Text(
                    "No tienes listas creadas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                var expanded by remember { mutableStateOf(false) }

                Box {
                    OutlinedButton(
                        onClick = { expanded = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ListAlt, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(selectedList?.name ?: "Selecciona una lista")
                    }

                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        lists.forEach { list ->
                            DropdownMenuItem(
                                text = { Text(list.name) },
                                onClick = {
                                    onSelectList(list)
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                Button(
                    onClick = onSaveToList,
                    enabled = !saving && info.found,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Guardar en lista") }
            }

            TextButton(
                onClick = onClear,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Descartar")
            }
        }
    }
}

