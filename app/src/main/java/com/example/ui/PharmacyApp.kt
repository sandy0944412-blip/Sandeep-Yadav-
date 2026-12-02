package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.firebase.CatalogRepository
import com.example.data.firebase.CustomerRepository
import com.example.data.model.UiState
import com.example.ui.screens.AboutUsScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CartAndCheckoutScreen
import com.example.ui.screens.ChatSupportScreen
import com.example.ui.screens.ComplaintsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LegalAndHelpScreen
import com.example.ui.screens.MedicineDetailScreen
import com.example.ui.screens.MedicineStoreScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OffersScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.PrescriptionsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.viewmodel.PharmacyViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

object PharmacyRoutes {
    const val HOME = "home"
    const val CATEGORIES = "categories"
    const val OFFERS = "offers"
    const val CHAT = "chat"
    const val PROFILE = "profile"
    const val MEDICINE_DETAIL = "medicine_detail/{medicineId}"
    const val CART = "cart"
    const val ORDERS = "orders"
    const val PRESCRIPTIONS = "prescriptions"
    const val COMPLAINTS = "complaints"
    const val NOTIFICATIONS = "notifications"
    const val ABOUT = "about"
    const val PRIVACY = "privacy"
    const val TERMS = "terms"
    const val HELP = "help"
    const val ADMIN = "admin"

    fun medicineDetail(id: String) = "medicine_detail/$id"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun ManasViharAppRoot(auth: FirebaseAuth = Firebase.auth) {
    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    if (showSplash) {
        SplashScreen(onSplashFinished = { showSplash = false })
    } else {
        val user = currentUser
        if (user == null) {
            AuthScreen(onAuthSuccess = { currentUser = auth.currentUser })
        } else {
            key(user.uid) {
                AuthenticatedPharmacyShell(
                    currentUserId = user.uid,
                    displayName = user.displayName ?: "Valued Customer",
                    email = user.email ?: "",
                    isEmailVerified = user.isEmailVerified,
                    onLoggedOut = { currentUser = null }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedPharmacyShell(
    currentUserId: String,
    displayName: String,
    email: String,
    isEmailVerified: Boolean,
    onLoggedOut: () -> Unit
) {
    val viewModel: PharmacyViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                PharmacyViewModel(
                    catalogRepo = CatalogRepository(db),
                    customerRepo = CustomerRepository(db),
                    currentUserId = currentUserId,
                    currentUserName = displayName,
                    currentUserEmail = email,
                    isEmailVerified = isEmailVerified
                )
            }
        }
    )

    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.feedback.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val medicinesState by viewModel.medicinesState.collectAsStateWithLifecycle()
    val offersState by viewModel.offersState.collectAsStateWithLifecycle()
    val couponsState by viewModel.couponsState.collectAsStateWithLifecycle()
    val bannersState by viewModel.bannersState.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val userOrders by viewModel.userOrders.collectAsStateWithLifecycle()
    val userPrescriptions by viewModel.userPrescriptions.collectAsStateWithLifecycle()
    val userComplaints by viewModel.userComplaints.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val chatThread by viewModel.chatThread.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val appliedCoupon by viewModel.appliedCoupon.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val storeSearchQuery by viewModel.storeSearchQuery.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()

    val adminOrders by viewModel.adminOrders.collectAsStateWithLifecycle()
    val adminPrescriptions by viewModel.adminPrescriptions.collectAsStateWithLifecycle()
    val adminComplaints by viewModel.adminComplaints.collectAsStateWithLifecycle()
    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
    val adminChatThreads by viewModel.adminChatThreads.collectAsStateWithLifecycle()

    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route

    val bottomTabs = remember {
        listOf(
            BottomNavTab(PharmacyRoutes.HOME, "Home", Icons.Filled.Home),
            BottomNavTab(PharmacyRoutes.CATEGORIES, "Categories", Icons.Filled.Category),
            BottomNavTab(PharmacyRoutes.OFFERS, "Offers", Icons.Filled.LocalOffer),
            BottomNavTab(PharmacyRoutes.CHAT, "Chat", Icons.Filled.ChatBubble),
            BottomNavTab(PharmacyRoutes.PROFILE, "Profile", Icons.Filled.Person)
        )
    }
    val topLevelRoutes = remember { bottomTabs.map { it.route }.toSet() }
    val showBottomChrome = currentRoute in topLevelRoutes

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateDrawerItem(route: String) {
        scope.launch { drawerState.close() }
        navController.navigate(route) { launchSingleTop = true }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(18.dp)
                    ) {
                        Column {
                            Surface(shape = RoundedCornerShape(12.dp), modifier = Modifier.size(48.dp)) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_pharmacy_logo),
                                    contentDescription = "Logo",
                                    contentScale = ContentScale.Crop
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                stringResource(R.string.brand_name_upper),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                stringResource(R.string.brand_tagline),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    if (isAdmin) {
                        NavigationDrawerItem(
                            label = { Text("Admin Dashboard") },
                            icon = { Icon(Icons.Filled.AdminPanelSettings, contentDescription = null) },
                            selected = currentRoute == PharmacyRoutes.ADMIN,
                            onClick = { navigateDrawerItem(PharmacyRoutes.ADMIN) }
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    }
                    NavigationDrawerItem(
                        label = { Text("My Orders") },
                        icon = { Icon(Icons.Filled.ReceiptLong, contentDescription = null) },
                        selected = currentRoute == PharmacyRoutes.ORDERS,
                        onClick = { navigateDrawerItem(PharmacyRoutes.ORDERS) }
                    )
                    NavigationDrawerItem(
                        label = { Text("My Prescriptions") },
                        icon = { Icon(Icons.Filled.UploadFile, contentDescription = null) },
                        selected = currentRoute == PharmacyRoutes.PRESCRIPTIONS,
                        onClick = { navigateDrawerItem(PharmacyRoutes.PRESCRIPTIONS) }
                    )
                    NavigationDrawerItem(
                        label = { Text("Offers & Coupons") },
                        icon = { Icon(Icons.Filled.LocalOffer, contentDescription = null) },
                        selected = currentRoute == PharmacyRoutes.OFFERS,
                        onClick = { navigateDrawerItem(PharmacyRoutes.OFFERS) }
                    )
                    NavigationDrawerItem(
                        label = { Text("Complaints & Feedback") },
                        icon = { Icon(Icons.Filled.Feedback, contentDescription = null) },
                        selected = currentRoute == PharmacyRoutes.COMPLAINTS,
                        onClick = { navigateDrawerItem(PharmacyRoutes.COMPLAINTS) }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    NavigationDrawerItem(
                        label = { Text("About Us") },
                        icon = { Icon(Icons.Filled.Info, contentDescription = null) },
                        selected = currentRoute == PharmacyRoutes.ABOUT,
                        onClick = { navigateDrawerItem(PharmacyRoutes.ABOUT) }
                    )
                    NavigationDrawerItem(
                        label = { Text("Contact Us") },
                        icon = { Icon(Icons.Filled.ChatBubble, contentDescription = null) },
                        selected = currentRoute == PharmacyRoutes.ABOUT,
                        onClick = { navigateDrawerItem(PharmacyRoutes.ABOUT) }
                    )
                    NavigationDrawerItem(
                        label = { Text("Privacy Policy") },
                        icon = { Icon(Icons.Filled.Policy, contentDescription = null) },
                        selected = currentRoute == PharmacyRoutes.PRIVACY,
                        onClick = { navigateDrawerItem(PharmacyRoutes.PRIVACY) }
                    )
                    NavigationDrawerItem(
                        label = { Text("Terms & Conditions") },
                        icon = { Icon(Icons.Filled.Policy, contentDescription = null) },
                        selected = currentRoute == PharmacyRoutes.TERMS,
                        onClick = { navigateDrawerItem(PharmacyRoutes.TERMS) }
                    )
                    NavigationDrawerItem(
                        label = { Text("Help & Support") },
                        icon = { Icon(Icons.Filled.Help, contentDescription = null) },
                        selected = currentRoute == PharmacyRoutes.HELP,
                        onClick = { navigateDrawerItem(PharmacyRoutes.HELP) }
                    )
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 680.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (showBottomChrome && !useRail) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            bottomTabs.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentRoute == tab.route,
                                    onClick = { navigateTopTab(tab.route) },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("bottom_nav_${tab.route}")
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
                    if (showBottomChrome && useRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            Spacer(modifier = Modifier.height(12.dp))
                            bottomTabs.forEach { tab ->
                                NavigationRailItem(
                                    selected = currentRoute == tab.route,
                                    onClick = { navigateTopTab(tab.route) },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = PharmacyRoutes.HOME,
                        modifier = Modifier.weight(1f).fillMaxSize()
                    ) {
                        composable(PharmacyRoutes.HOME) {
                            HomeScreen(
                                medicinesState = medicinesState,
                                offersState = offersState,
                                bannersState = bannersState,
                                userProfile = userProfile,
                                cartCount = cartItems.sumOf { it.quantity }.toInt(),
                                notificationCount = notifications.size,
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onOpenNotifications = { navController.navigate(PharmacyRoutes.NOTIFICATIONS) },
                                onOpenProfile = { navigateTopTab(PharmacyRoutes.PROFILE) },
                                onOpenCart = { navController.navigate(PharmacyRoutes.CART) },
                                onOpenSearch = {
                                    viewModel.setSelectedCategory("All")
                                    navigateTopTab(PharmacyRoutes.CATEGORIES)
                                },
                                onSelectCategory = { cat ->
                                    viewModel.setSelectedCategory(cat)
                                    navigateTopTab(PharmacyRoutes.CATEGORIES)
                                },
                                onOpenMedicineDetail = { id -> navController.navigate(PharmacyRoutes.medicineDetail(id)) },
                                onAddToCart = { viewModel.addToCart(it) },
                                onToggleWishlist = { viewModel.toggleWishlist(it) },
                                onOpenOffers = { navigateTopTab(PharmacyRoutes.OFFERS) },
                                onOpenChat = { navigateTopTab(PharmacyRoutes.CHAT) },
                                onOpenPrescriptions = { navController.navigate(PharmacyRoutes.PRESCRIPTIONS) }
                            )
                        }

                        composable(PharmacyRoutes.CATEGORIES) {
                            MedicineStoreScreen(
                                medicinesState = medicinesState,
                                selectedCategory = selectedCategory,
                                searchQuery = storeSearchQuery,
                                wishlistIds = userProfile?.wishlistIds ?: emptyList(),
                                onCategoryChange = { viewModel.setSelectedCategory(it) },
                                onSearchQueryChange = { viewModel.setStoreSearchQuery(it) },
                                onAddToCart = { viewModel.addToCart(it) },
                                onToggleWishlist = { viewModel.toggleWishlist(it) },
                                onViewDetails = { id -> navController.navigate(PharmacyRoutes.medicineDetail(id)) }
                            )
                        }

                        composable(PharmacyRoutes.OFFERS) {
                            OffersScreen(
                                offersState = offersState,
                                couponsState = couponsState,
                                onCopyCoupon = { viewModel.emitMessage(it) },
                                onShopNow = { navigateTopTab(PharmacyRoutes.CATEGORIES) }
                            )
                        }

                        composable(PharmacyRoutes.CHAT) {
                            ChatSupportScreen(
                                chatThread = chatThread,
                                messages = chatMessages,
                                userOrders = userOrders,
                                onSendMessage = { text, type, img, ordId ->
                                    viewModel.sendCustomerMessage(text, type, img, ordId)
                                }
                            )
                        }

                        composable(PharmacyRoutes.PROFILE) {
                            val meds = (medicinesState as? UiState.Success)?.data ?: emptyList()
                            val wishIds = userProfile?.wishlistIds ?: emptyList()
                            ProfileScreen(
                                userProfile = userProfile,
                                fallbackName = displayName,
                                fallbackEmail = email,
                                isAdmin = isAdmin,
                                ordersCount = userOrders.size,
                                prescriptionsCount = userPrescriptions.size,
                                complaintsCount = userComplaints.size,
                                notificationsCount = notifications.size,
                                wishlistedMedicines = meds.filter { it.id in wishIds },
                                onUpdateProfile = { n, p, a, list -> viewModel.updateUserProfile(n, p, a, list) },
                                onOpenOrders = { navController.navigate(PharmacyRoutes.ORDERS) },
                                onOpenPrescriptions = { navController.navigate(PharmacyRoutes.PRESCRIPTIONS) },
                                onOpenComplaints = { navController.navigate(PharmacyRoutes.COMPLAINTS) },
                                onOpenNotifications = { navController.navigate(PharmacyRoutes.NOTIFICATIONS) },
                                onOpenMedicineDetail = { id -> navController.navigate(PharmacyRoutes.medicineDetail(id)) },
                                onAddToCart = { viewModel.addToCart(it) },
                                onOpenAdminDashboard = { navController.navigate(PharmacyRoutes.ADMIN) },
                                onLoggedOut = onLoggedOut
                            )
                        }

                        composable(
                            route = PharmacyRoutes.MEDICINE_DETAIL,
                            arguments = listOf(navArgument("medicineId") { type = NavType.StringType })
                        ) { entry ->
                            val medId = entry.arguments?.getString("medicineId").orEmpty()
                            val meds = (medicinesState as? UiState.Success)?.data ?: emptyList()
                            val medicine = meds.firstOrNull { it.id == medId }
                            val wishIds = userProfile?.wishlistIds ?: emptyList()
                            MedicineDetailScreen(
                                medicine = medicine,
                                isWishlisted = medId in wishIds,
                                onBack = { navController.popBackStack() },
                                onToggleWishlist = { viewModel.toggleWishlist(medId) },
                                onAddToCart = { viewModel.addToCart(it) },
                                onBuyNow = {
                                    viewModel.addToCart(it)
                                    navController.navigate(PharmacyRoutes.CART)
                                },
                                onOpenPrescriptions = { navController.navigate(PharmacyRoutes.PRESCRIPTIONS) }
                            )
                        }

                        composable(PharmacyRoutes.CART) {
                            CartAndCheckoutScreen(
                                cartItems = cartItems,
                                couponsState = couponsState,
                                appliedCoupon = appliedCoupon,
                                userProfile = userProfile,
                                prescriptions = userPrescriptions,
                                onBack = { navController.popBackStack() },
                                onUpdateQty = { id, qty -> viewModel.updateCartQty(id, qty) },
                                onApplyCoupon = { code, sub -> viewModel.applyCouponCode(code, sub) },
                                onClearCoupon = { viewModel.clearCoupon() },
                                onUploadPrescription = { pat, doc, notes, img, cb ->
                                    viewModel.uploadPrescription(pat, doc, notes, img, cb)
                                },
                                onPlaceOrder = { n, p, a, pay, rxId, onOk ->
                                    viewModel.placeOrder(n, p, a, pay, rxId, onOk)
                                },
                                onViewOrders = {
                                    navController.popBackStack()
                                    navController.navigate(PharmacyRoutes.ORDERS)
                                },
                                onBrowseStore = {
                                    navController.popBackStack()
                                    navigateTopTab(PharmacyRoutes.CATEGORIES)
                                }
                            )
                        }

                        composable(PharmacyRoutes.ORDERS) {
                            OrdersScreen(
                                orders = userOrders,
                                onBack = { navController.popBackStack() },
                                onCancelOrder = { viewModel.cancelOrder(it) }
                            )
                        }

                        composable(PharmacyRoutes.PRESCRIPTIONS) {
                            PrescriptionsScreen(
                                prescriptions = userPrescriptions,
                                userProfile = userProfile,
                                onBack = { navController.popBackStack() },
                                onUploadPrescription = { p, d, n, img ->
                                    viewModel.uploadPrescription(p, d, n, img)
                                }
                            )
                        }

                        composable(PharmacyRoutes.COMPLAINTS) {
                            ComplaintsScreen(
                                userProfile = userProfile,
                                complaints = userComplaints,
                                onBack = { navController.popBackStack() },
                                onSubmitComplaint = { n, m, o, c, d, s, r, img, ok ->
                                    viewModel.submitComplaint(n, m, o, c, d, s, r, img, ok)
                                }
                            )
                        }

                        composable(PharmacyRoutes.NOTIFICATIONS) {
                            NotificationsScreen(
                                notifications = notifications,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(PharmacyRoutes.ABOUT) {
                            AboutUsScreen(
                                onBack = { navController.popBackStack() },
                                onOpenChat = { navigateTopTab(PharmacyRoutes.CHAT) }
                            )
                        }

                        composable(PharmacyRoutes.PRIVACY) {
                            LegalAndHelpScreen(
                                title = "Privacy Policy",
                                contentBody = "Manas Vihar Pharmacy protects your personal health records, uploaded prescriptions, contact details, and order history under strict access controls.\n\n• Prescriptions are visible exclusively to you and licensed Manas Vihar Pharmacy pharmacists.\n• Personal contact and address details are isolated to your account.\n• We never sell or share customer medical history with third-party advertisers.",
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(PharmacyRoutes.TERMS) {
                            LegalAndHelpScreen(
                                title = "Terms & Conditions",
                                contentBody = "1. Regulated Medicines (Schedule H / H1 / X): Dispensed strictly upon valid registered medical practitioner prescription upload and pharmacist verification in compliance with the Indian Drugs and Cosmetics Act, 1940.\n\n2. Pricing & Coupons: All prices are inclusive of applicable GST.\n\n3. Cancellations: Orders may be cancelled prior to packing and dispatch.",
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(PharmacyRoutes.HELP) {
                            LegalAndHelpScreen(
                                title = "Help & Support",
                                contentBody = "Need help with an order, medicine availability, or prescription verification?\n\n• Live Pharmacist Chat: Tap the Chat tab anytime.\n• WhatsApp & Phone: +91 98390 45120\n• Store Hours: Mon – Sun, 7:30 AM – 11:00 PM\n• Address: Shop 14, Manas Vihar Market, Indira Nagar, Lucknow, UP 226016",
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(PharmacyRoutes.ADMIN) {
                            AdminDashboardScreen(
                                medicinesState = medicinesState,
                                offersState = offersState,
                                couponsState = couponsState,
                                bannersState = bannersState,
                                orders = adminOrders,
                                prescriptions = adminPrescriptions,
                                complaints = adminComplaints,
                                users = adminUsers,
                                chatThreads = adminChatThreads,
                                onBack = { navController.popBackStack() },
                                onSeedCatalog = { viewModel.adminSeedCatalog() },
                                onSaveMedicine = { m, ok -> viewModel.adminSaveMedicine(m, ok) },
                                onDeleteMedicine = { viewModel.adminDeleteMedicine(it) },
                                onSaveOffer = { o, ok -> viewModel.adminSaveOffer(o, ok) },
                                onDeleteOffer = { viewModel.adminDeleteOffer(it) },
                                onSaveCoupon = { c, ok -> viewModel.adminSaveCoupon(c, ok) },
                                onDeleteCoupon = { viewModel.adminDeleteCoupon(it) },
                                onSaveBanner = { b, ok -> viewModel.adminSaveBanner(b, ok) },
                                onDeleteBanner = { viewModel.adminDeleteBanner(it) },
                                onUpdateOrder = { id, os, ps, rx -> viewModel.adminUpdateOrder(id, os, ps, rx) },
                                onVerifyPrescription = { id, st, n -> viewModel.adminVerifyPrescription(id, st, n) },
                                onUpdateComplaint = { id, st, r -> viewModel.adminUpdateComplaint(id, st, r) },
                                onToggleUserStatus = { viewModel.adminToggleUserStatus(it) },
                                onObserveChatMessages = { uid -> viewModel.observeThreadMessagesForAdmin(uid) },
                                onReplyChat = { uid, txt -> viewModel.adminReplyChat(uid, txt) },
                                onSendNotification = { t, title, msg, type -> viewModel.adminBroadcastNotification(t, title, msg, type) }
                            )
                        }
                    }
                }
            }
        }
    }
}
