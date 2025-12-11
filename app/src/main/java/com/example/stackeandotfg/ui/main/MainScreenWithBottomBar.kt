package com.example.stackeandotfg.ui.main

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.stackeandotfg.R
import com.example.stackeandotfg.data.ThemeMode
import com.example.stackeandotfg.ui.chat.AiChatScreen
import com.example.stackeandotfg.ui.home.HomeMenuScreen
import com.example.stackeandotfg.ui.inventory.InventoryScreen
import com.example.stackeandotfg.ui.recipes.RecipesScreen
import com.example.stackeandotfg.ui.scanner.CameraBarcodeScannerScreen
import com.example.stackeandotfg.ui.settings.SettingsScreen
import com.example.stackeandotfg.ui.shoppinglist.ShoppingListScreen
import com.example.stackeandotfg.ui.stats.StatsScreen
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

data class BottomNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun MainScreenWithBottomBar(
    auth: FirebaseAuth,
    onLoggedOut: () -> Unit,
    themeMode: ThemeMode,
    isDarkTheme: Boolean,
    onChangeThemeMode: (ThemeMode) -> Unit
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    // Rutas
    val ROUTE_HOME = "home_tab"
    val ROUTE_INVENTORY = "inventory_tab"
    val ROUTE_SHOPPING = "shopping_tab"
    val ROUTE_SCANNER = "scanner_tab"
    val ROUTE_RECIPES = "recipes_tab"
    val ROUTE_CHAT = "chat_tab"
    val ROUTE_STATS = "stats_tab"
    val ROUTE_SETTINGS = "settings_screen"

    val bottomItems = listOf(
        BottomNavItem(ROUTE_HOME, "Inicio", Icons.Filled.Home),
        BottomNavItem(ROUTE_INVENTORY, "Despensa", Icons.Filled.Inventory2),
        BottomNavItem(ROUTE_SHOPPING, "Listas", Icons.AutoMirrored.Filled.ListAlt),
        BottomNavItem(ROUTE_RECIPES, "Recetas", Icons.Filled.RestaurantMenu),
        BottomNavItem(ROUTE_CHAT, "Chef IA", Icons.Filled.SmartToy)
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun goHome() {
        navController.navigate(ROUTE_HOME) {
            popUpTo(ROUTE_HOME) {
                inclusive = false
                saveState = false
            }
            launchSingleTop = true
            restoreState = false
        }
    }

    val drawerGradient = Brush.verticalGradient(
        listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
            MaterialTheme.colorScheme.background
        )
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier
                    .fillMaxHeight()
                    .background(drawerGradient),
                drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)
            ) {
                Spacer(Modifier.height(10.dp))

                // Branding superior
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, top = 6.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logoapp),
                        contentDescription = "Logo Stackeando",
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                    Column {
                        Text(
                            text = "Stackeando",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tu despensa inteligente",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                )

                Spacer(Modifier.height(8.dp))

                DrawerHeader(auth = auth)

                Spacer(Modifier.height(6.dp))

                DrawerSectionLabel(text = "Navegación")

                DrawerItem(
                    icon = Icons.Filled.Home,
                    label = "Inicio",
                    selected = currentRoute == ROUTE_HOME
                ) {
                    scope.launch { drawerState.close() }
                    goHome()
                }

                DrawerItem(
                    icon = Icons.Filled.Inventory2,
                    label = "Despensa",
                    selected = currentRoute == ROUTE_INVENTORY
                ) {
                    scope.launch { drawerState.close() }
                    navigateTop(ROUTE_INVENTORY)
                }

                DrawerItem(
                    icon = Icons.AutoMirrored.Filled.ListAlt,
                    label = "Listas de la compra",
                    selected = currentRoute == ROUTE_SHOPPING
                ) {
                    scope.launch { drawerState.close() }
                    navigateTop(ROUTE_SHOPPING)
                }

                DrawerItem(
                    icon = Icons.Filled.QrCodeScanner,
                    label = "Escanear código",
                    selected = currentRoute == ROUTE_SCANNER
                ) {
                    scope.launch { drawerState.close() }
                    navigateTop(ROUTE_SCANNER)
                }

                DrawerItem(
                    icon = Icons.Filled.RestaurantMenu,
                    label = "Recetas",
                    selected = currentRoute == ROUTE_RECIPES
                ) {
                    scope.launch { drawerState.close() }
                    navigateTop(ROUTE_RECIPES)
                }

                DrawerItem(
                    icon = Icons.Filled.SmartToy,
                    label = "Chef IA",
                    selected = currentRoute == ROUTE_CHAT
                ) {
                    scope.launch { drawerState.close() }
                    navigateTop(ROUTE_CHAT)
                }

                DrawerItem(
                    icon = Icons.Filled.BarChart,
                    label = "Estadísticas",
                    selected = currentRoute == ROUTE_STATS
                ) {
                    scope.launch { drawerState.close() }
                    navigateTop(ROUTE_STATS)
                }

                Spacer(Modifier.height(8.dp))

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                )

                Spacer(Modifier.height(6.dp))

                DrawerSectionLabel(text = "Cuenta")

                DrawerItem(
                    icon = Icons.Filled.Settings,
                    label = "Ajustes",
                    selected = currentRoute == ROUTE_SETTINGS
                ) {
                    scope.launch { drawerState.close() }
                    navController.navigate(ROUTE_SETTINGS) { launchSingleTop = true }
                }

                Spacer(modifier = Modifier.weight(1f))

                NavigationDrawerItem(
                    icon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    label = {
                        Text(
                            "Cerrar sesión",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        auth.signOut()
                        onLoggedOut()
                    },
                    colors = NavigationDrawerItemDefaults.colors(
                        unselectedContainerColor = Color.Transparent
                    ),
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )

                Spacer(Modifier.height(12.dp))
            }
        }
    ) {
        Scaffold(
            bottomBar = {
                NavigationBar(
                    tonalElevation = 6.dp,
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    bottomItems.forEach { item ->
                        val selected = currentRoute == item.route

                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (item.route == ROUTE_HOME) goHome()
                                else navigateTop(item.route)
                            },
                            icon = {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label
                                )
                            },
                            label = {
                                Text(
                                    item.label,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = ROUTE_HOME,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(ROUTE_HOME) {
                    HomeMenuScreen(
                        onSignedOut = {
                            auth.signOut()
                            onLoggedOut()
                        },
                        onGoInventory = { navigateTop(ROUTE_INVENTORY) },
                        onGoShopping = { navigateTop(ROUTE_SHOPPING) },
                        onGoScanner = { navigateTop(ROUTE_SCANNER) },
                        onGoRecipes = { navigateTop(ROUTE_RECIPES) },
                        onGoChat = { navigateTop(ROUTE_CHAT) },
                        onGoStats = { navigateTop(ROUTE_STATS) },
                        onGoSettings = {
                            navController.navigate(ROUTE_SETTINGS) { launchSingleTop = true }
                        },
                        themeMode = themeMode,
                        isDarkTheme = isDarkTheme,
                        onChangeThemeMode = onChangeThemeMode,
                        onOpenDrawer = { scope.launch { drawerState.open() } }
                    )
                }

                composable(ROUTE_INVENTORY) {
                    InventoryScreen()
                }

                composable(ROUTE_SHOPPING) {
                    ShoppingListScreen(
                        onGoScanner = {
                            navController.navigate(ROUTE_SCANNER) { launchSingleTop = true }
                        }
                    )
                }

                composable(ROUTE_SCANNER) {
                    CameraBarcodeScannerScreen(
                        onBarcodeDetected = { },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(ROUTE_RECIPES) {
                    RecipesScreen()
                }

                composable(ROUTE_CHAT) {
                    AiChatScreen()
                }

                composable(ROUTE_STATS) {
                    StatsScreen(
                        showBack = true,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(ROUTE_SETTINGS) {
                    SettingsScreen(
                        auth = auth,
                        themeMode = themeMode,
                        isDarkTheme = isDarkTheme,
                        onChangeThemeMode = onChangeThemeMode,
                        onLoggedOut = onLoggedOut
                    )
                }
            }
        }
    }
}

/* ---------------- DRAWER UI ---------------- */

@Composable
private fun DrawerHeader(auth: FirebaseAuth) {
    val user = auth.currentUser
    val name = user?.displayName?.takeIf { it.isNotBlank() } ?: "Usuario"
    val email = user?.email ?: ""

    val initial = name.trim().ifBlank { "U" }.first().uppercaseChar()

    androidx.compose.material3.Card(
        shape = RoundedCornerShape(22.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = androidx.compose.material3.CardDefaults.cardElevation(3.dp),
        modifier = Modifier
            .padding(horizontal = 14.dp)
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initial.toString(),
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (email.isNotBlank()) {
                    Text(
                        text = email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "Stackeando · Tu despensa inteligente",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    Spacer(Modifier.height(10.dp))

    Text(
        text = "Stackeando",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.ExtraBold,
        modifier = Modifier.padding(horizontal = 18.dp)
    )
    Text(
        text = "Compra, control y predicción en un solo lugar",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 18.dp)
    )
}

@Composable
private fun DrawerSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .padding(horizontal = 18.dp, vertical = 6.dp)
    )
}

@Composable
private fun DrawerItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null
            )
        },
        label = {
            Text(
                label,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
        },
        selected = selected,
        onClick = onClick,
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
            unselectedContainerColor = Color.Transparent
        ),
        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
    )
}