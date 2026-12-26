package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.LocalMall
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalMall
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.alerts.NotificationHelper
import com.example.auth.performSignOut
import com.example.data.AquaRepository
import com.example.data.DealerStatus
import com.example.data.ProductCategory
import com.example.ui.AquaViewModel
import com.example.ui.UiState
import com.example.ui.components.NotificationCenterSheet
import com.example.ui.components.buildLiveNotifications
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CartCheckoutScreen
import com.example.ui.screens.HomeTrackerScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ServiceScreen
import com.example.ui.screens.StoreScreen
import com.example.ui.theme.AquaPureTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val systemDark = isSystemInDarkTheme()
            var darkModeOverride by rememberSaveable { mutableStateOf<Boolean?>(null) }
            val isDarkMode = darkModeOverride ?: systemDark
            AquaPureTheme(darkTheme = isDarkMode) {
                AquaPureRoot(
                    isDarkMode = isDarkMode,
                    onToggleDarkMode = { darkModeOverride = it }
                )
            }
        }
    }
}

private enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Monitor", Icons.Rounded.WaterDrop, Icons.Outlined.WaterDrop),
    STORE("Store", Icons.Rounded.LocalMall, Icons.Outlined.LocalMall),
    CART("Cart", Icons.Rounded.ShoppingCart, Icons.Outlined.ShoppingCart),
    SERVICE("Service", Icons.Rounded.Build, Icons.Outlined.Build),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.Person)
}

@Composable
private fun AquaPureRoot(
    isDarkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedAppShell(
                user = user,
                isDarkMode = isDarkMode,
                onToggleDarkMode = onToggleDarkMode
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedAppShell(
    user: FirebaseUser,
    isDarkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: AquaViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                AquaViewModel.fromUser(AquaRepository(db), user)
            }
        }
    )

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val purifiersState by vm.purifiersState.collectAsStateWithLifecycle()
    val waterLogsState by vm.waterLogsState.collectAsStateWithLifecycle()
    val cartState by vm.cartState.collectAsStateWithLifecycle()
    val myOrdersState by vm.myOrdersState.collectAsStateWithLifecycle()
    val myBookingsState by vm.myBookingsState.collectAsStateWithLifecycle()
    val adminUsersState by vm.adminUsersState.collectAsStateWithLifecycle()
    val adminOrdersState by vm.adminOrdersState.collectAsStateWithLifecycle()
    val adminBookingsState by vm.adminBookingsState.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()
    val isSubmitting by vm.isSubmitting.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val primaryUnit = (purifiersState as? UiState.Success)?.data?.firstOrNull()
    val cartCount = (cartState as? UiState.Success)?.data?.sumOf { it.quantity } ?: 0L
    val myOrders = (myOrdersState as? UiState.Success)?.data.orEmpty()
    val myBookings = (myBookingsState as? UiState.Success)?.data.orEmpty()
    val liveNotifications = remember(profile, primaryUnit, myOrders, myBookings) {
        buildLiveNotifications(profile, primaryUnit, myOrders, myBookings)
    }

    var activeTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    var showAdminScreen by rememberSaveable { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var pendingStoreCategory by remember { mutableStateOf(ProductCategory.ALL) }
    var dealerModeEnabled by rememberSaveable { mutableStateOf(false) }

    var lastObservedDealerStatus by remember { mutableStateOf<DealerStatus?>(null) }
    LaunchedEffect(profile?.dealerStatus) {
        val status = profile?.parsedDealerStatus ?: return@LaunchedEffect
        val prev = lastObservedDealerStatus
        if (prev != null && prev != DealerStatus.APPROVED && status == DealerStatus.APPROVED) {
            NotificationHelper.sendLocalAlert(
                context = context,
                title = "Dealer Account Approved!",
                body = "Wholesale pricing and bulk ordering are now active for your account.",
                notificationId = 2002
            )
        }
        lastObservedDealerStatus = status
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.clearToast()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (!showAdminScreen) {
                    TopAppBar(
                        title = {
                            Text(
                                text = when (activeTab) {
                                    AppTab.HOME -> "HydroPure"
                                    AppTab.STORE -> "Purifier Store"
                                    AppTab.CART -> "Cart & Orders"
                                    AppTab.SERVICE -> "Service Booking"
                                    AppTab.PROFILE -> "My Account"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        },
                        actions = {
                            IconButton(
                                onClick = { onToggleDarkMode(!isDarkMode) },
                                modifier = Modifier.testTag("topbar_dark_mode_button")
                            ) {
                                Icon(
                                    imageVector = if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = if (isDarkMode) "Switch to light mode" else "Switch to dark mode"
                                )
                            }
                            IconButton(
                                onClick = { showNotificationsSheet = true },
                                modifier = Modifier.testTag("topbar_notifications_button")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (liveNotifications.isNotEmpty()) {
                                            Badge { Text(if (liveNotifications.size > 99) "99+" else "${liveNotifications.size}") }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Notifications,
                                        contentDescription = "Open notifications"
                                    )
                                }
                            }
                            if (activeTab != AppTab.CART) {
                                IconButton(
                                    onClick = { activeTab = AppTab.CART },
                                    modifier = Modifier.testTag("topbar_cart_button")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (cartCount > 0L) {
                                                Badge { Text(if (cartCount > 99) "99+" else "$cartCount") }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Outlined.ShoppingCart, contentDescription = "Open cart")
                                    }
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                }
            },
            bottomBar = {
                if (!useRail && !showAdminScreen) {
                    NavigationBar {
                        AppTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    val iconVec = if (selected) tab.selectedIcon else tab.unselectedIcon
                                    if (tab == AppTab.CART && cartCount > 0L) {
                                        BadgedBox(badge = { Badge { Text("$cartCount") } }) {
                                            Icon(iconVec, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(iconVec, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && !showAdminScreen) {
                    NavigationRail {
                        AppTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    if (showAdminScreen && vm.isAdminAccount) {
                        AdminPanelScreen(
                            usersState = adminUsersState,
                            ordersState = adminOrdersState,
                            bookingsState = adminBookingsState,
                            onApproveDealer = vm::adminSetDealerStatus,
                            onUpdateOrderStatus = vm::adminSetOrderStatus,
                            onUpdateBookingStatus = vm::adminSetBookingStatus,
                            onBack = { showAdminScreen = false }
                        )
                    } else {
                        when (activeTab) {
                            AppTab.HOME -> HomeTrackerScreen(
                                profileState = profileState,
                                purifiersState = purifiersState,
                                waterLogsState = waterLogsState,
                                todayKey = vm.todayKey(),
                                onLogWater = { ml, unit -> vm.logWaterIntake(ml, unit) },
                                onUpdateReading = vm::updatePurifierReading,
                                onResetFilter = vm::resetFilterStage,
                                onNavigateToFilters = {
                                    pendingStoreCategory = ProductCategory.FILTERS
                                    activeTab = AppTab.STORE
                                },
                                onNavigateToService = { activeTab = AppTab.SERVICE }
                            )
                            AppTab.STORE -> StoreScreen(
                                profile = profile,
                                isAdmin = vm.isAdminAccount,
                                initialCategory = pendingStoreCategory,
                                onCategoryConsumed = { pendingStoreCategory = ProductCategory.ALL },
                                dealerModeEnabled = dealerModeEnabled,
                                onDealerModeChanged = { dealerModeEnabled = it },
                                onAddToCart = vm::addToCart,
                                onNavigateToDealerApply = { activeTab = AppTab.PROFILE }
                            )
                            AppTab.CART -> CartCheckoutScreen(
                                profile = profile,
                                cartState = cartState,
                                ordersState = myOrdersState,
                                isSubmitting = isSubmitting,
                                onUpdateQty = vm::updateCartQty,
                                onRemoveItem = vm::removeFromCart,
                                onPlaceOrder = vm::placeOrder,
                                onCancelOrder = vm::cancelOrder,
                                onBrowseStore = { activeTab = AppTab.STORE }
                            )
                            AppTab.SERVICE -> ServiceScreen(
                                profile = profile,
                                primaryUnit = primaryUnit,
                                bookingsState = myBookingsState,
                                isSubmitting = isSubmitting,
                                onBookService = vm::bookService,
                                onCancelBooking = vm::cancelBooking
                            )
                            AppTab.PROFILE -> ProfileScreen(
                                profile = profile,
                                isAdmin = vm.isAdminAccount,
                                isDarkMode = isDarkMode,
                                onToggleDarkMode = onToggleDarkMode,
                                isSubmitting = isSubmitting,
                                onSaveProfile = vm::updateProfile,
                                onApplyDealer = vm::applyForDealer,
                                onOpenAdminPanel = { showAdminScreen = true },
                                onSignOut = { performSignOut(credentialManager, scope) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNotificationsSheet) {
        NotificationCenterSheet(
            items = liveNotifications,
            onDismiss = { showNotificationsSheet = false }
        )
    }
}
