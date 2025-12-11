package com.example.stackeandotfg.ui.stats

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.stackeandotfg.data.model.Product
import com.example.stackeandotfg.util.DayMonthFormatter
import com.example.stackeandotfg.util.toLocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    showBack: Boolean = false,
    onBack: () -> Unit = {},
    viewModel: StatsViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()

    val gradient = Brush.verticalGradient(
        listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
            MaterialTheme.colorScheme.background
        )
    )

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Timeline,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Estadísticas", fontWeight = FontWeight.SemiBold)
                    }
                },
                navigationIcon = {
                    if (showBack) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Volver"
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refrescar"
                        )
                    }
                }
            )
        }
    ) { padding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(gradient)
        ) {
            when {
                state.loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) { CircularProgressIndicator() }
                }

                state.error != null -> {
                    ErrorStatsCard(
                        message = state.error!!,
                        onRetry = { viewModel.refresh() }
                    )
                }

                state.products.isEmpty() -> {
                    EmptyStatsState()
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        // HERO
                        item {
                            StatsHeroCardPro(
                                totalProducts = state.totalProducts,
                                totalPurchases = state.totalPurchases,
                                soonCount = state.soonProducts.size,
                                topCount = state.topProducts.size
                            )
                        }

                        // RESUMEN (✅ ahora incluye valor estimado)
                        item {
                            StatsHeaderSummary(
                                totalProducts = state.totalProducts,
                                totalPurchases = state.totalPurchases,
                                mostBought = state.mostBought,
                                estimatedValue = state.estimatedPantryValue
                            )
                        }

                        // ✅ NUEVA MINI GRÁFICA
                        item {
                            SectionCardPro(
                                title = "Actividad de compras",
                                subtitle = "Visual rápido de lo que más repites",
                                icon = Icons.Filled.BarChart,
                                badgeText = state.activityChartProducts.takeIf { it.isNotEmpty() }?.let { "Top ${it.size}" }
                            ) {
                                if (state.activityChartProducts.isEmpty()) {
                                    SoftEmptyInline(
                                        icon = Icons.Filled.ShoppingCart,
                                        text = "Aún no hay compras suficientes para mostrar actividad."
                                    )
                                } else {
                                    ActivityMiniChartPro(
                                        products = state.activityChartProducts
                                    )
                                }
                            }
                        }

                        // PRÓXIMAS COMPRAS
                        item {
                            SectionCardPro(
                                title = "Próximas compras sugeridas",
                                subtitle = "Lo que deberías reponer en los próximos días",
                                icon = Icons.AutoMirrored.Filled.TrendingUp,
                                badgeText = state.soonProducts.takeIf { it.isNotEmpty() }?.size?.toString()
                            ) {
                                if (state.soonProducts.isEmpty()) {
                                    SoftEmptyInline(
                                        icon = Icons.Filled.Inventory2,
                                        text = "No hay productos urgentes. Tu despensa va al día 👌"
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        state.soonProducts.forEach { product ->
                                            SoonTimelineItemPro(
                                                product = product,
                                                formatter = DayMonthFormatter
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // CADUCIDADES
                        item {
                            val badge = when {
                                state.expiredProducts.isNotEmpty() ->
                                    "⚠ ${state.expiredProducts.size}"
                                state.expiringSoonProducts.isNotEmpty() ->
                                    "${state.expiringSoonProducts.size}"
                                else -> null
                            }

                            SectionCardPro(
                                title = "Caducidades",
                                subtitle = "Control de productos próximos a caducar",
                                icon = Icons.Filled.WarningAmber,
                                badgeText = badge
                            ) {
                                when {
                                    state.expiredProducts.isEmpty() && state.expiringSoonProducts.isEmpty() -> {
                                        SoftEmptyInline(
                                            icon = Icons.Filled.Inventory2,
                                            text = "Sin alertas de caducidad por ahora ✅"
                                        )
                                    }

                                    else -> {
                                        if (state.expiredProducts.isNotEmpty()) {
                                            Text(
                                                text = "Caducados",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Spacer(Modifier.height(6.dp))

                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                state.expiredProducts.forEach { p ->
                                                    ExpiryInlineItemPro(
                                                        product = p,
                                                        label = "Caducó",
                                                        isDanger = true
                                                    )
                                                }
                                            }

                                            Spacer(Modifier.height(12.dp))
                                        }

                                        if (state.expiringSoonProducts.isNotEmpty()) {
                                            Text(
                                                text = "Caducan pronto",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Spacer(Modifier.height(6.dp))

                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                state.expiringSoonProducts.forEach { p ->
                                                    ExpiryInlineItemPro(
                                                        product = p,
                                                        label = "Caduca",
                                                        isDanger = false
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // TOP PRODUCTOS
                        item {
                            SectionCardPro(
                                title = "Productos estrella",
                                subtitle = "Lo que más compras",
                                icon = Icons.Filled.Star,
                                badgeText = state.topProducts.takeIf { it.isNotEmpty() }?.let { "Top ${it.size}" }
                            ) {
                                if (state.topProducts.isEmpty()) {
                                    SoftEmptyInline(
                                        icon = Icons.Filled.ShoppingCart,
                                        text = "Aún no hay suficientes compras para mostrar un ranking."
                                    )
                                } else {
                                    TopProductsRankingPro(products = state.topProducts)
                                }
                            }
                        }

                        item { Spacer(Modifier.height(8.dp)) }
                    }
                }
            }
        }
    }
}

/* ------------ EMPTY STATE ------------ */

@Composable
private fun EmptyStatsState() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.BarChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Aún no hay datos",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Añade productos y registra compras para ver estadísticas.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/* ------------ HERO PRO ------------ */

@Composable
private fun StatsHeroCardPro(
    totalProducts: Int,
    totalPurchases: Int,
    soonCount: Int,
    topCount: Int
) {
    Card(
        shape = RoundedCornerShape(26.dp),
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        elevation = CardDefaults.cardElevation(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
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
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Tu actividad en Stackeando",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Controla tu despensa, tus compras y detecta patrones de consumo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HeroKpiChipPro(
                        icon = Icons.Filled.Inventory2,
                        label = "Productos",
                        value = totalProducts.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    HeroKpiChipPro(
                        icon = Icons.Filled.ShoppingCart,
                        label = "Compras",
                        value = totalPurchases.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HeroKpiChipPro(
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        label = "Sugerencias",
                        value = soonCount.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    HeroKpiChipPro(
                        icon = Icons.Filled.Whatshot,
                        label = "Ranking",
                        value = topCount.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroKpiChipPro(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.16f),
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
                    .size(30.dp)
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
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold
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

/* ------------ RESUMEN DETALLADO (✅ ahora con valor estimado) ------------ */

@Composable
private fun StatsHeaderSummary(
    totalProducts: Int,
    totalPurchases: Int,
    mostBought: Product?,
    estimatedValue: Double
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Resumen detallado",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            SummaryCard(
                title = "Productos guardados",
                value = totalProducts.toString(),
                subtitle = "En tu despensa",
                icon = Icons.Filled.Inventory2,
                modifier = Modifier.weight(1f)
            )
            SummaryCard(
                title = "Compras registradas",
                value = totalPurchases.toString(),
                subtitle = "Historial de consumo",
                icon = Icons.Filled.ShoppingCart,
                modifier = Modifier.weight(1f)
            )
        }

        // ✅ NUEVO KPI
        SummaryCard(
            title = "Valor estimado",
            value = "${String.format("%.2f", estimatedValue)} €",
            subtitle = "Calculado con precio × cantidad",
            icon = Icons.Filled.BarChart,
            modifier = Modifier.fillMaxWidth()
        )

        mostBought?.let { top ->
            SummaryCard(
                title = "Producto estrella",
                value = top.name,
                subtitle = "Comprado ${top.timesBought} veces",
                icon = Icons.Filled.Star,
                highlight = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SummaryCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    highlight: Boolean = false,
    @SuppressLint("ModifierParameter") modifier: Modifier = Modifier
) {
    val bg = if (highlight) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }

    val shape: Shape = RoundedCornerShape(20.dp)

    Surface(
        modifier = modifier.heightIn(min = 96.dp),
        shape = shape,
        color = bg,
        tonalElevation = if (highlight) 4.dp else 1.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (highlight)
                        MaterialTheme.colorScheme.onPrimaryContainer
                    else
                        MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/* ------------ SECCIONES PRO ------------ */

@Composable
private fun SectionCardPro(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeText: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                badgeText?.let {
                    AssistChip(
                        onClick = {},
                        label = {
                            Text(
                                text = it,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SoftEmptyInline(
    icon: ImageVector,
    text: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/* ------------ ✅ MINI GRÁFICA SIMPLE ------------ */

@Composable
private fun ActivityMiniChartPro(
    products: List<Product>
) {
    val max = products.maxOfOrNull { it.timesBought }?.coerceAtLeast(1) ?: 1

    // Barras simples sin librerías externas
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        products.forEach { p ->
            val fraction = (p.timesBought.toFloat() / max.toFloat()).coerceIn(0f, 1f)

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                // Valor arriba
                Text(
                    text = p.timesBought.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((80 * fraction).dp.coerceAtLeast(6.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primary)
                )

                Spacer(Modifier.height(6.dp))

                // Etiqueta corta
                Text(
                    text = p.name.take(8),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    Spacer(Modifier.height(8.dp))

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Gráfica basada en el número de veces comprado por producto.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(10.dp)
        )
    }
}

/* ------------ PRÓXIMAS COMPRAS (TIMELINE PRO) ------------ */

@Composable
private fun SoonTimelineItemPro(
    product: Product,
    formatter: java.time.format.DateTimeFormatter
) {
    val date = product.nextSuggested?.toLocalDate()

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }

        Spacer(Modifier.width(8.dp))

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            tonalElevation = 1.dp,
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (product.timesBought > 0) {
                        Text(
                            text = "Comprado ${product.timesBought} veces",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Para",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = date?.let { formatter.format(it) } ?: "-",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

/* ------------ CADUCIDAD INLINE ITEM ------------ */

@Composable
private fun ExpiryInlineItemPro(
    product: Product,
    label: String,
    isDanger: Boolean
) {
    val date = product.expiryDate?.toLocalDate()

    val bg = if (isDanger)
        MaterialTheme.colorScheme.error.copy(alpha = 0.08f)
    else
        MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isDanger) Icons.Filled.ErrorOutline else Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = if (isDanger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )

            Column(Modifier.weight(1f)) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (product.quantity > 0) {
                    Text(
                        text = "Cantidad: ${product.quantity} ${product.unit}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = date?.let { DayMonthFormatter.format(it) } ?: "-",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/* ------------ TOP PRODUCTOS (RANKING PRO) ------------ */

@Composable
private fun TopProductsRankingPro(products: List<Product>) {
    val maxTimes = products.maxOfOrNull { it.timesBought }?.coerceAtLeast(1) ?: 1

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        products.forEachIndexed { index, product ->
            TopProductRowPro(
                rank = index + 1,
                name = product.name,
                times = product.timesBought,
                maxTimes = maxTimes
            )
        }
    }
}

@Composable
private fun TopProductRowPro(
    rank: Int,
    name: String,
    times: Int,
    maxTimes: Int
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            if (rank == 1) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surface
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (rank == 1)
                            MaterialTheme.colorScheme.onPrimary
                        else
                            MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.ShoppingCart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "x$times",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                val fraction = (times.toFloat() / maxTimes.toFloat()).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}

/* ------------ ERRORES ------------ */

@Composable
private fun ErrorStatsCard(
    message: String,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Ups, algo ha fallado",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.error
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = onRetry) { Text("Reintentar") }
            }
        }
    }
}
