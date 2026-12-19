package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.AppConfig
import com.example.data.MarketplaceRepository
import com.example.data.OrderStatus
import com.example.data.ServiceItem
import com.example.ui.MarketplaceViewModel
import com.example.ui.UiState
import com.example.ui.components.FloatingBottomNav
import com.example.ui.components.FloatingNavItem
import com.example.ui.screens.AdminBroadcastAndSettingsScreen
import com.example.ui.screens.AdminCatalogScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AdminOrderDetailScreen
import com.example.ui.screens.AdminUsersScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ContactSupportScreen
import com.example.ui.screens.CustomerHomeScreen
import com.example.ui.screens.MyOrdersScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OrderConfirmationScreen
import com.example.ui.screens.OrderDetailScreen
import com.example.ui.screens.PlaceOrderScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ServiceDetailScreen
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.VortexStudioTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VortexStudioApp()
        }
    }
}

private sealed interface AppScreen {
    data object MainTab : AppScreen
    data class ServiceDetail(val service: ServiceItem) : AppScreen
    data class PlaceOrder(val initialService: ServiceItem?) : AppScreen
    data class OrderConfirmed(val orderCode: String) : AppScreen
    data class CustomerOrderDetail(val orderId: String) : AppScreen
    data class AdminOrderDetail(val orderId: String) : AppScreen
    data object Support : AppScreen
}

@Composable
private fun VortexStudioApp() {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    if (user == null) {
        VortexStudioTheme(darkTheme = true) {
            AuthScreen(onAuthSuccess = {})
        }
    } else {
        key(user.uid) {
            AuthenticatedMarketplaceShell(user = user)
        }
    }
}

@Composable
private fun AuthenticatedMarketplaceShell(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: MarketplaceViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MarketplaceViewModel(
                    repository = MarketplaceRepository(db),
                    currentUserId = user.uid,
                    userEmail = user.email.orEmpty(),
                    userEmailVerified = user.isEmailVerified,
                    userDisplayName = user.displayName.orEmpty(),
                    userPhotoUrl = user.photoUrl?.toString().orEmpty()
                )
            }
        }
    )

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val configState by vm.appConfigState.collectAsStateWithLifecycle()
    val servicesState by vm.servicesState.collectAsStateWithLifecycle()
    val bannersState by vm.bannersState.collectAsStateWithLifecycle()
    val customerOrdersState by vm.customerOrdersState.collectAsStateWithLifecycle()
    val customerNotificationsState by vm.customerNotificationsState.collectAsStateWithLifecycle()
    val isAdmin by vm.isAdmin.collectAsStateWithLifecycle()
    val adminMode by vm.adminModeActive.collectAsStateWithLifecycle()
    val darkOverride by vm.localDarkOverride.collectAsStateWithLifecycle()
    val feedback by vm.feedback.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val config = (configState as? UiState.Success)?.data ?: AppConfig()
    val services = vm.effectiveServices(servicesState)
    val banners = vm.effectiveBanners(bannersState)
    val customerOrders = (customerOrdersState as? UiState.Success)?.data.orEmpty()
    val customerNotifications = (customerNotificationsState as? UiState.Success)?.data.orEmpty()
    val unreadCount = customerNotifications.count { !it.read }

    val darkTheme = darkOverride ?: profile?.darkTheme ?: true

    var customerTab by remember { mutableStateOf("home") }
    var adminTab by remember { mutableStateOf("dashboard") }
    var ordersFilter by remember { mutableStateOf<OrderStatus?>(null) }
    var currentScreen by remember { mutableStateOf<AppScreen>(AppScreen.MainTab) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it.message)
            vm.clearFeedback()
        }
    }

    VortexStudioTheme(darkTheme = darkTheme, accentPreset = config.accentPreset) {
        // Maintenance gate for non-admins
        if (!isAdmin && config.maintenanceMode) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Maintenance Mode", style = MaterialTheme.typography.headlineLarge)
                        Text(
                            config.maintenanceMessage,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                }
            }
            return@VortexStudioTheme
        }

        val showBottomNav = currentScreen == AppScreen.MainTab

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = if (feedback?.isError == true) StatusRejected else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (feedback?.isError == true) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            bottomBar = {
                if (showBottomNav) {
                    if (adminMode && isAdmin) {
                        FloatingBottomNav(
                            items = listOf(
                                FloatingNavItem("dashboard", "Home", Icons.Outlined.Dashboard, Icons.Rounded.Dashboard),
                                FloatingNavItem("catalog", "Catalog", Icons.Outlined.Category, Icons.Rounded.Category),
                                FloatingNavItem("users", "Users", Icons.Outlined.Group, Icons.Rounded.Group),
                                FloatingNavItem("settings", "Settings", Icons.Outlined.Settings, Icons.Rounded.Settings),
                            ),
                            selectedId = adminTab,
                            onSelect = { adminTab = it }
                        )
                    } else {
                        FloatingBottomNav(
                            items = listOf(
                                FloatingNavItem("home", "Home", Icons.Outlined.Home, Icons.Rounded.Home),
                                FloatingNavItem("services", "Services", Icons.Outlined.Category, Icons.Rounded.Category),
                                FloatingNavItem("orders", "Orders", Icons.Outlined.ReceiptLong, Icons.Rounded.ReceiptLong),
                                FloatingNavItem("alerts", "Alerts", Icons.Outlined.Notifications, Icons.Rounded.Notifications, badgeCount = unreadCount),
                                FloatingNavItem("profile", "Profile", Icons.Outlined.Person, Icons.Rounded.Person),
                            ),
                            selectedId = customerTab,
                            onSelect = { customerTab = it }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                AnimatedContent(
                    targetState = Triple(adminMode && isAdmin, currentScreen, if (adminMode && isAdmin) adminTab else customerTab),
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "app_router"
                ) { (inAdmin, screen, activeTab) ->
                    when (screen) {
                        is AppScreen.ServiceDetail -> {
                            ServiceDetailScreen(
                                service = screen.service,
                                onBack = { currentScreen = AppScreen.MainTab },
                                onPlaceOrder = { currentScreen = AppScreen.PlaceOrder(it) }
                            )
                        }
                        is AppScreen.PlaceOrder -> {
                            PlaceOrderScreen(
                                services = services,
                                initialService = screen.initialService,
                                isSubmitting = isBusy,
                                onBack = { currentScreen = AppScreen.MainTab },
                                onSubmit = { svc, title, reqs, inst, links, atts ->
                                    vm.placeOrder(svc, title, reqs, inst, links, atts) { code ->
                                        currentScreen = AppScreen.OrderConfirmed(code)
                                    }
                                }
                            )
                        }
                        is AppScreen.OrderConfirmed -> {
                            OrderConfirmationScreen(
                                orderCode = screen.orderCode,
                                onViewOrders = {
                                    ordersFilter = null
                                    customerTab = "orders"
                                    currentScreen = AppScreen.MainTab
                                },
                                onGoHome = {
                                    customerTab = "home"
                                    currentScreen = AppScreen.MainTab
                                }
                            )
                        }
                        is AppScreen.CustomerOrderDetail -> {
                            val order = customerOrders.firstOrNull { it.id == screen.orderId }
                            if (order != null) {
                                OrderDetailScreen(
                                    order = order,
                                    messagesFlow = remember(order.id) { vm.observeMessages(order, isAdminView = false) },
                                    onBack = { currentScreen = AppScreen.MainTab },
                                    onRequestCancel = { vm.requestCancelOrder(it) },
                                    onSubmitFeedback = { id, r, fb -> vm.submitFeedback(id, r, fb) },
                                    onSendMessage = { txt -> vm.sendOrderMessage(order, txt, isAdminView = false) }
                                )
                            } else {
                                currentScreen = AppScreen.MainTab
                            }
                        }
                        is AppScreen.AdminOrderDetail -> {
                            val adminOrdersState by vm.adminOrdersState.collectAsStateWithLifecycle()
                            val adminOrders = (adminOrdersState as? UiState.Success)?.data.orEmpty()
                            val order = adminOrders.firstOrNull { it.id == screen.orderId }
                            if (order != null) {
                                AdminOrderDetailScreen(
                                    order = order,
                                    messagesFlow = remember(order.id) { vm.observeMessages(order, isAdminView = true) },
                                    adminNoteFlow = remember(order.id) { vm.repository.observeAdminNote(order.id, vm.currentUserId) },
                                    onBack = { currentScreen = AppScreen.MainTab },
                                    onUpdateStatus = { st, eta, msg, reason ->
                                        vm.adminUpdateOrderStatus(order, st, eta, msg, reason)
                                    },
                                    onSaveInternalNote = { note -> vm.adminSaveNote(order.id, note) },
                                    onSendMessage = { txt -> vm.sendOrderMessage(order, txt, isAdminView = true) }
                                )
                            } else {
                                currentScreen = AppScreen.MainTab
                            }
                        }
                        is AppScreen.Support -> {
                            ContactSupportScreen(
                                config = config,
                                onBack = { currentScreen = AppScreen.MainTab }
                            )
                        }
                        is AppScreen.MainTab -> {
                            if (inAdmin) {
                                val adminOrdersState by vm.adminOrdersState.collectAsStateWithLifecycle()
                                val adminUsersState by vm.adminUsersState.collectAsStateWithLifecycle()
                                val adminNotifState by vm.adminNotificationsState.collectAsStateWithLifecycle()
                                val adminOrders = (adminOrdersState as? UiState.Success)?.data.orEmpty()
                                val adminUsers = (adminUsersState as? UiState.Success)?.data.orEmpty()
                                val adminNotifs = (adminNotifState as? UiState.Success)?.data.orEmpty()

                                when (activeTab) {
                                    "dashboard" -> AdminDashboardScreen(
                                        orders = adminOrders,
                                        users = adminUsers,
                                        servicesCount = services.size,
                                        onSwitchToCustomer = { vm.setAdminMode(false) },
                                        onBootstrapCatalog = { vm.bootstrapCatalog() },
                                        onExportCsv = { vm.repository.buildOrdersCsvReport(adminOrders) },
                                        onOpenOrder = { currentScreen = AppScreen.AdminOrderDetail(it.id) }
                                    )
                                    "catalog" -> AdminCatalogScreen(
                                        services = services,
                                        banners = banners,
                                        onUpsertService = { vm.adminUpsertService(it) },
                                        onToggleService = { id, a -> vm.adminToggleService(id, a) },
                                        onDeleteService = { vm.adminDeleteService(it) },
                                        onUpsertBanner = { vm.adminUpsertBanner(it) },
                                        onToggleBanner = { id, a -> vm.adminToggleBanner(id, a) },
                                        onDeleteBanner = { vm.adminDeleteBanner(it) }
                                    )
                                    "users" -> AdminUsersScreen(
                                        users = adminUsers,
                                        orders = adminOrders,
                                        onToggleAccountDisabled = { uid, dis -> vm.adminSetUserStatus(uid, dis) },
                                        onSendDirectNotification = { uid, t, b ->
                                            vm.adminSendNotification(listOf(uid), t, b, type = "BROADCAST")
                                        }
                                    )
                                    "settings" -> AdminBroadcastAndSettingsScreen(
                                        config = config,
                                        orders = adminOrders,
                                        notifications = adminNotifs,
                                        onSendNotification = { recips, t, b -> vm.adminSendNotification(recips, t, b) },
                                        onSaveConfig = { vm.adminSaveAppConfig(it) }
                                    )
                                }
                            } else {
                                when (activeTab) {
                                    "home" -> CustomerHomeScreen(
                                        config = config,
                                        profile = profile,
                                        services = services,
                                        banners = banners,
                                        orders = customerOrders,
                                        unreadNotifCount = unreadCount,
                                        isAdmin = isAdmin,
                                        showServicesCatalogOnly = false,
                                        onOpenAdmin = { vm.setAdminMode(true) },
                                        onServiceClick = { currentScreen = AppScreen.ServiceDetail(it) },
                                        onQuickPlaceOrder = { currentScreen = AppScreen.PlaceOrder(null) },
                                        onOpenOrdersFilter = { filter ->
                                            ordersFilter = filter
                                            customerTab = "orders"
                                        },
                                        onOpenSupport = { currentScreen = AppScreen.Support },
                                        onOpenNotifications = { customerTab = "alerts" },
                                        onOpenProfile = { customerTab = "profile" }
                                    )
                                    "services" -> CustomerHomeScreen(
                                        config = config,
                                        profile = profile,
                                        services = services,
                                        banners = banners,
                                        orders = customerOrders,
                                        unreadNotifCount = unreadCount,
                                        isAdmin = isAdmin,
                                        showServicesCatalogOnly = true,
                                        onOpenAdmin = { vm.setAdminMode(true) },
                                        onServiceClick = { currentScreen = AppScreen.ServiceDetail(it) },
                                        onQuickPlaceOrder = { currentScreen = AppScreen.PlaceOrder(null) },
                                        onOpenOrdersFilter = { filter ->
                                            ordersFilter = filter
                                            customerTab = "orders"
                                        },
                                        onOpenSupport = { currentScreen = AppScreen.Support },
                                        onOpenNotifications = { customerTab = "alerts" },
                                        onOpenProfile = { customerTab = "profile" }
                                    )
                                    "orders" -> MyOrdersScreen(
                                        orders = customerOrders,
                                        initialFilter = ordersFilter,
                                        onOrderClick = { currentScreen = AppScreen.CustomerOrderDetail(it.id) },
                                        onPlaceOrderClick = { currentScreen = AppScreen.PlaceOrder(null) }
                                    )
                                    "alerts" -> NotificationsScreen(
                                        notifications = customerNotifications,
                                        onMarkRead = { vm.markNotificationRead(it) },
                                        onDelete = { vm.deleteNotification(it) },
                                        onOpenOrder = { orderId ->
                                            if (customerOrders.any { it.id == orderId }) {
                                                currentScreen = AppScreen.CustomerOrderDetail(orderId)
                                            }
                                        }
                                    )
                                    "profile" -> ProfileScreen(
                                        profile = profile,
                                        config = config,
                                        orders = customerOrders,
                                        darkTheme = darkTheme,
                                        isAdmin = isAdmin,
                                        onOpenAdmin = { vm.setAdminMode(true) },
                                        onOpenSupport = { currentScreen = AppScreen.Support },
                                        onSaveProfile = { n, p, c, e, s, d -> vm.updateProfile(n, p, c, e, s, d) },
                                        onToggleTheme = { vm.toggleTheme(it) },
                                        onToggleSound = { vm.toggleSoundAlerts(it) },
                                        onLogout = { signOut(credentialManager, scope) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
