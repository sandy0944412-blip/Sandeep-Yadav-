package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatMessage
import com.example.data.model.ChatThread
import com.example.data.model.Complaint
import com.example.data.model.ComplaintStatus
import com.example.data.model.Coupon
import com.example.data.model.Medicine
import com.example.data.model.Offer
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PHARMACY_CATEGORIES
import com.example.data.model.Prescription
import com.example.data.model.PrescriptionStatus
import com.example.data.model.PromoBanner
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.util.PharmacyImage
import com.example.ui.util.formatInr
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    medicinesState: UiState<List<Medicine>>,
    offersState: UiState<List<Offer>>,
    couponsState: UiState<List<Coupon>>,
    bannersState: UiState<List<PromoBanner>>,
    orders: List<Order>,
    prescriptions: List<Prescription>,
    complaints: List<Complaint>,
    users: List<UserProfile>,
    chatThreads: List<ChatThread>,
    onBack: () -> Unit,
    onSeedCatalog: () -> Unit,
    onSaveMedicine: (Medicine, () -> Unit) -> Unit,
    onDeleteMedicine: (String) -> Unit,
    onSaveOffer: (Offer, () -> Unit) -> Unit,
    onDeleteOffer: (String) -> Unit,
    onSaveCoupon: (Coupon, () -> Unit) -> Unit,
    onDeleteCoupon: (String) -> Unit,
    onSaveBanner: (PromoBanner, () -> Unit) -> Unit,
    onDeleteBanner: (String) -> Unit,
    onUpdateOrder: (String, String, String, Boolean) -> Unit,
    onVerifyPrescription: (String, String, String) -> Unit,
    onUpdateComplaint: (String, String, String) -> Unit,
    onToggleUserStatus: (UserProfile) -> Unit,
    onObserveChatMessages: (String) -> Flow<List<ChatMessage>>,
    onReplyChat: (String, String) -> Unit,
    onSendNotification: (String, String, String, String) -> Unit
) {
    val tabs = listOf("Overview", "Medicines", "Orders & Rx", "Offers & Banners", "Chats", "Support & Users")
    var selectedTab by remember { mutableIntStateOf(0) }

    var editingMedicine by remember { mutableStateOf<Medicine?>(null) }
    var showNewMedicineDialog by remember { mutableStateOf(false) }
    var editingOffer by remember { mutableStateOf<Offer?>(null) }
    var showNewOfferDialog by remember { mutableStateOf(false) }
    var editingCoupon by remember { mutableStateOf<Coupon?>(null) }
    var showNewCouponDialog by remember { mutableStateOf(false) }
    var editingBanner by remember { mutableStateOf<PromoBanner?>(null) }
    var showNewBannerDialog by remember { mutableStateOf(false) }
    var activeChatThread by remember { mutableStateOf<ChatThread?>(null) }

    val medicines = (medicinesState as? UiState.Success)?.data ?: emptyList()
    val offers = (offersState as? UiState.Success)?.data ?: emptyList()
    val coupons = (couponsState as? UiState.Success)?.data ?: emptyList()
    val banners = (bannersState as? UiState.Success)?.data ?: emptyList()

    if (showNewMedicineDialog || editingMedicine != null) {
        MedicineEditorDialog(
            initial = editingMedicine,
            onDismiss = { showNewMedicineDialog = false; editingMedicine = null },
            onSave = { med ->
                onSaveMedicine(med) {
                    showNewMedicineDialog = false
                    editingMedicine = null
                }
            }
        )
    }
    if (showNewOfferDialog || editingOffer != null) {
        OfferEditorDialog(
            initial = editingOffer,
            onDismiss = { showNewOfferDialog = false; editingOffer = null },
            onSave = { off ->
                onSaveOffer(off) {
                    showNewOfferDialog = false
                    editingOffer = null
                }
            }
        )
    }
    if (showNewCouponDialog || editingCoupon != null) {
        CouponEditorDialog(
            initial = editingCoupon,
            onDismiss = { showNewCouponDialog = false; editingCoupon = null },
            onSave = { c ->
                onSaveCoupon(c) {
                    showNewCouponDialog = false
                    editingCoupon = null
                }
            }
        )
    }
    if (showNewBannerDialog || editingBanner != null) {
        BannerEditorDialog(
            initial = editingBanner,
            onDismiss = { showNewBannerDialog = false; editingBanner = null },
            onSave = { b ->
                onSaveBanner(b) {
                    showNewBannerDialog = false
                    editingBanner = null
                }
            }
        )
    }
    if (activeChatThread != null) {
        AdminChatThreadDialog(
            thread = activeChatThread!!,
            messagesFlow = onObserveChatMessages(activeChatThread!!.userId),
            onSendReply = { text -> onReplyChat(activeChatThread!!.userId, text) },
            onDismiss = { activeChatThread = null }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pharmacy Admin Dashboard") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedTab == 1) {
                FloatingActionButton(
                    onClick = { showNewMedicineDialog = true },
                    modifier = Modifier.testTag("admin_add_medicine_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Medicine")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) }
                    )
                }
            }

            when (selectedTab) {
                0 -> AdminOverviewTab(
                    medicines = medicines,
                    orders = orders,
                    users = users,
                    prescriptions = prescriptions,
                    complaints = complaints,
                    onSeedCatalog = onSeedCatalog
                )
                1 -> AdminMedicinesTab(
                    medicines = medicines,
                    onEdit = { editingMedicine = it },
                    onDelete = onDeleteMedicine,
                    onQuickRestock = { med ->
                        onSaveMedicine(med.copy(stockQuantity = med.stockQuantity + 20L)) {}
                    }
                )
                2 -> AdminOrdersAndRxTab(
                    orders = orders,
                    prescriptions = prescriptions,
                    onUpdateOrder = onUpdateOrder,
                    onVerifyPrescription = onVerifyPrescription
                )
                3 -> AdminOffersAndBannersTab(
                    offers = offers,
                    coupons = coupons,
                    banners = banners,
                    onAddOffer = { showNewOfferDialog = true },
                    onEditOffer = { editingOffer = it },
                    onDeleteOffer = onDeleteOffer,
                    onAddCoupon = { showNewCouponDialog = true },
                    onEditCoupon = { editingCoupon = it },
                    onDeleteCoupon = onDeleteCoupon,
                    onAddBanner = { showNewBannerDialog = true },
                    onEditBanner = { editingBanner = it },
                    onDeleteBanner = onDeleteBanner
                )
                4 -> AdminChatsTab(
                    threads = chatThreads,
                    onOpenThread = { activeChatThread = it }
                )
                5 -> AdminSupportAndUsersTab(
                    complaints = complaints,
                    users = users,
                    onUpdateComplaint = onUpdateComplaint,
                    onToggleUserStatus = onToggleUserStatus,
                    onSendNotification = onSendNotification
                )
            }
        }
    }
}

@Composable
private fun AdminOverviewTab(
    medicines: List<Medicine>,
    orders: List<Order>,
    users: List<UserProfile>,
    prescriptions: List<Prescription>,
    complaints: List<Complaint>,
    onSeedCatalog: () -> Unit
) {
    val totalSales = orders.filter { it.orderStatus != OrderStatus.CANCELLED.name }.sumOf { it.totalAmount }
    val pendingOrders = orders.count {
        it.orderStatus in listOf(OrderStatus.PLACED.name, OrderStatus.PHARMACIST_VERIFYING.name, OrderStatus.CONFIRMED.name)
    }
    val pendingRx = prescriptions.count { it.status == PrescriptionStatus.PENDING_VERIFICATION.name }
    val openComplaints = complaints.count { it.status != ComplaintStatus.RESOLVED.name }
    val lowStockMeds = medicines.filter { it.stockQuantity <= 25L }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard("Total Sales", formatInr(totalSales), Modifier.weight(1f))
                KpiCard("Total Orders", orders.size.toString(), Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard("Total Customers", users.size.toString(), Modifier.weight(1f))
                KpiCard("Pending Orders", pendingOrders.toString(), Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard("Pending Rx", pendingRx.toString(), Modifier.weight(1f))
                KpiCard("Open Complaints", openComplaints.toString(), Modifier.weight(1f))
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Sales & Inventory Summary", style = MaterialTheme.typography.titleMedium)
                    Text("Active SKU Count: ${medicines.size} across ${PHARMACY_CATEGORIES.size} categories")
                    Text("Low Stock Alerts (<= 25 units): ${lowStockMeds.size}")
                    val avgOrder = if (orders.isNotEmpty()) totalSales / orders.size else 0.0
                    Text("Average Order Value: ${formatInr(avgOrder)}")
                    if (medicines.isEmpty()) {
                        Button(onClick = onSeedCatalog) {
                            Text("Initialize Default Pharmacy Catalog")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AdminMedicinesTab(
    medicines: List<Medicine>,
    onEdit: (Medicine) -> Unit,
    onDelete: (String) -> Unit,
    onQuickRestock: (Medicine) -> Unit
) {
    var categoryFilter by remember { mutableStateOf("All") }
    val filtered = medicines.filter { categoryFilter == "All" || it.category == categoryFilter }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(listOf("All") + PHARMACY_CATEGORIES) { cat ->
                FilterChip(
                    selected = categoryFilter == cat,
                    onClick = { categoryFilter = cat },
                    label = { Text(cat) }
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered, key = { it.id }) { med ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PharmacyImage(
                            imageData = med.imageData,
                            category = med.category,
                            contentDescription = med.name,
                            modifier = Modifier.size(56.dp).clip(MaterialTheme.shapes.small)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(med.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${med.category} • ${formatInr(med.sellingPrice)} (MRP ${formatInr(med.mrp)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text("Stock: ${med.stockQuantity} units", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(onClick = { onQuickRestock(med) }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Text("+20")
                        }
                        IconButton(onClick = { onEdit(med) }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit medicine")
                        }
                        IconButton(onClick = { onDelete(med.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete medicine", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminOrdersAndRxTab(
    orders: List<Order>,
    prescriptions: List<Prescription>,
    onUpdateOrder: (String, String, String, Boolean) -> Unit,
    onVerifyPrescription: (String, String, String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Prescription Verifications (${prescriptions.size})", style = MaterialTheme.typography.titleLarge) }
        items(prescriptions, key = { it.id }) { rx ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PharmacyImage(
                            imageData = rx.imageData,
                            category = "Healthcare Products",
                            contentDescription = rx.patientName,
                            modifier = Modifier.size(68.dp).clip(MaterialTheme.shapes.small)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Patient: ${rx.patientName}", style = MaterialTheme.typography.titleMedium)
                            Text("Status: ${PrescriptionStatus.fromRaw(rx.status).label}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            onVerifyPrescription(rx.id, PrescriptionStatus.VERIFIED.name, "Verified by Pharmacist")
                        }) { Text("Verify Rx") }
                        OutlinedButton(onClick = {
                            onVerifyPrescription(rx.id, PrescriptionStatus.REJECTED.name, "Unclear / Expired Rx")
                        }) { Text("Reject") }
                    }
                }
            }
        }

        item { Text("Customer Orders (${orders.size})", style = MaterialTheme.typography.titleLarge) }
        items(orders, key = { it.id }) { order ->
            var showStatusMenu by remember { mutableStateOf(false) }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("#${order.id.take(8).uppercase()} • ${order.customerName}", style = MaterialTheme.typography.titleSmall)
                        Text(formatInr(order.totalAmount), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Text("Phone: ${order.customerPhone} • ${order.deliveryAddress}", style = MaterialTheme.typography.bodySmall)
                    Text("Payment: ${order.paymentMethod} (${order.paymentStatus})", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box {
                            OutlinedButton(onClick = { showStatusMenu = true }) {
                                Text("Status: ${OrderStatus.fromRaw(order.orderStatus).label}")
                            }
                            DropdownMenu(expanded = showStatusMenu, onDismissRequest = { showStatusMenu = false }) {
                                OrderStatus.entries.forEach { st ->
                                    DropdownMenuItem(
                                        text = { Text(st.label) },
                                        onClick = {
                                            showStatusMenu = false
                                            onUpdateOrder(
                                                order.id,
                                                st.name,
                                                if (st == OrderStatus.DELIVERED) "PAID" else order.paymentStatus,
                                                true
                                            )
                                        }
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

@Composable
private fun AdminOffersAndBannersTab(
    offers: List<Offer>,
    coupons: List<Coupon>,
    banners: List<PromoBanner>,
    onAddOffer: () -> Unit,
    onEditOffer: (Offer) -> Unit,
    onDeleteOffer: (String) -> Unit,
    onAddCoupon: () -> Unit,
    onEditCoupon: (Coupon) -> Unit,
    onDeleteCoupon: (String) -> Unit,
    onAddBanner: () -> Unit,
    onEditBanner: (PromoBanner) -> Unit,
    onDeleteBanner: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Offers (${offers.size})", style = MaterialTheme.typography.titleLarge)
                Button(onClick = onAddOffer) { Text("+ Offer") }
            }
        }
        items(offers, key = { it.id }) { offer ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(offer.title, style = MaterialTheme.typography.titleSmall)
                        Text("${offer.discountLabel} • ${if (offer.active) "Active" else "Paused"}", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onEditOffer(offer) }) { Icon(Icons.Filled.Edit, contentDescription = "Edit offer") }
                    IconButton(onClick = { onDeleteOffer(offer.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Delete offer") }
                }
            }
        }

        item {
            HorizontalDivider()
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Coupons (${coupons.size})", style = MaterialTheme.typography.titleLarge)
                Button(onClick = onAddCoupon) { Text("+ Coupon") }
            }
        }
        items(coupons, key = { it.id }) { coupon ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${coupon.code} (${coupon.discountPercent}% OFF)", style = MaterialTheme.typography.titleSmall)
                        Text(coupon.description, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onEditCoupon(coupon) }) { Icon(Icons.Filled.Edit, contentDescription = "Edit coupon") }
                    IconButton(onClick = { onDeleteCoupon(coupon.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Delete coupon") }
                }
            }
        }

        item {
            HorizontalDivider()
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Promotional Banners (${banners.size})", style = MaterialTheme.typography.titleLarge)
                Button(onClick = onAddBanner) { Text("+ Banner") }
            }
        }
        items(banners, key = { it.id }) { banner ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(banner.title, style = MaterialTheme.typography.titleSmall)
                        Text(banner.subtitle, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onEditBanner(banner) }) { Icon(Icons.Filled.Edit, contentDescription = "Edit banner") }
                    IconButton(onClick = { onDeleteBanner(banner.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Delete banner") }
                }
            }
        }
    }
}

@Composable
private fun AdminChatsTab(
    threads: List<ChatThread>,
    onOpenThread: (ChatThread) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Text("Live Customer Support Threads (${threads.size})", style = MaterialTheme.typography.titleLarge) }
        items(threads, key = { it.userId }) { thread ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                onClick = { onOpenThread(thread) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(thread.customerName, style = MaterialTheme.typography.titleMedium)
                        Text(thread.lastMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (thread.unreadByAdmin > 0) {
                        StatusPill(
                            label = "${thread.unreadByAdmin} new",
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSupportAndUsersTab(
    complaints: List<Complaint>,
    users: List<UserProfile>,
    onUpdateComplaint: (String, String, String) -> Unit,
    onToggleUserStatus: (UserProfile) -> Unit,
    onSendNotification: (String, String, String, String) -> Unit
) {
    var notifTitle by remember { mutableStateOf("") }
    var notifMessage by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Broadcast Notification", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedTextField(value = notifTitle, onValueChange = { notifTitle = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notifMessage, onValueChange = { notifMessage = it }, label = { Text("Message to all customers") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onSendNotification("ALL", notifTitle, notifMessage, "GENERAL")
                            notifTitle = ""
                            notifMessage = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Send Broadcast") }
                }
            }
        }

        item { Text("Customer Complaints (${complaints.size})", style = MaterialTheme.typography.titleLarge) }
        items(complaints, key = { it.id }) { comp ->
            var reply by remember { mutableStateOf(comp.adminResponse ?: "") }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${comp.customerName} • ${comp.category} (${comp.rating}/5 ★)", style = MaterialTheme.typography.titleSmall)
                    Text(comp.description, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = reply, onValueChange = { reply = it }, label = { Text("Admin Response") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onUpdateComplaint(comp.id, ComplaintStatus.IN_PROGRESS.name, reply) }) {
                            Text("In Progress")
                        }
                        Button(onClick = { onUpdateComplaint(comp.id, ComplaintStatus.RESOLVED.name, reply) }) {
                            Text("Resolve")
                        }
                    }
                }
            }
        }

        item { Text("Customer Accounts (${users.size})", style = MaterialTheme.typography.titleLarge) }
        items(users, key = { it.userId }) { user ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(user.name, style = MaterialTheme.typography.titleSmall)
                        Text("${user.email} • ${user.accountStatus}", style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(onClick = { onToggleUserStatus(user) }) {
                        Text(if (user.accountStatus == "ACTIVE") "Block" else "Activate")
                    }
                }
            }
        }
    }
}
