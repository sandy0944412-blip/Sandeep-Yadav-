package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CartItem
import com.example.data.model.Coupon
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.Prescription
import com.example.data.model.PrescriptionStatus
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.util.PharmacyImage
import com.example.ui.util.encodeUriToCompressedBase64
import com.example.ui.util.formatInr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartAndCheckoutScreen(
    cartItems: List<CartItem>,
    couponsState: UiState<List<Coupon>>,
    appliedCoupon: Coupon?,
    userProfile: UserProfile?,
    prescriptions: List<Prescription>,
    onBack: () -> Unit,
    onUpdateQty: (String, Long) -> Unit,
    onApplyCoupon: (String, Double) -> Unit,
    onClearCoupon: () -> Unit,
    onUploadPrescription: (String, String, String, String, (String) -> Unit) -> Unit,
    onPlaceOrder: (String, String, String, String, String?, (String) -> Unit) -> Unit,
    onViewOrders: () -> Unit,
    onBrowseStore: () -> Unit
) {
    val context = LocalContext.current
    var couponInput by remember { mutableStateOf(appliedCoupon?.code ?: "") }
    var customerName by remember(userProfile?.name) { mutableStateOf(userProfile?.name ?: "") }
    var customerPhone by remember(userProfile?.phone) { mutableStateOf(userProfile?.phone ?: "") }
    var deliveryAddress by remember(userProfile?.defaultAddress) {
        mutableStateOf(userProfile?.defaultAddress ?: "Manas Vihar Market, Indira Nagar, Lucknow")
    }
    var selectedPayment by remember { mutableStateOf(PaymentMethod.UPI) }
    var selectedPrescriptionId by remember(prescriptions) {
        mutableStateOf(prescriptions.firstOrNull()?.id)
    }
    var confirmedOrderId by remember { mutableStateOf<String?>(null) }

    val rxPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = encodeUriToCompressedBase64(context, uri)
            if (encoded != null) {
                onUploadPrescription(
                    customerName.ifBlank { "Patient" },
                    "",
                    "Uploaded during checkout",
                    encoded
                ) { newId ->
                    selectedPrescriptionId = newId
                }
            }
        }
    }

    val subtotal = cartItems.sumOf { it.sellingPrice * it.quantity }
    val discount = if (appliedCoupon != null && subtotal >= appliedCoupon.minOrderAmount) {
        minOf(subtotal * (appliedCoupon.discountPercent / 100.0), appliedCoupon.maxDiscountAmount)
    } else 0.0
    val deliveryFee = if (cartItems.isEmpty() || subtotal >= 499.0) 0.0 else 35.0
    val grandTotal = (subtotal - discount + deliveryFee).coerceAtLeast(0.0)
    val hasRxItems = cartItems.any { it.prescriptionRequired }
    val activeCoupons = ((couponsState as? UiState.Success)?.data ?: emptyList()).filter { it.active }

    if (confirmedOrderId != null) {
        AlertDialog(
            onDismissRequest = { confirmedOrderId = null },
            icon = {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp)
                )
            },
            title = { Text("Order Placed Successfully!") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Order ID: ${confirmedOrderId!!.take(8).uppercase()}")
                    Text("Payment: ${selectedPayment.label}")
                    if (hasRxItems) {
                        Text("Our licensed pharmacist is reviewing your uploaded prescription before dispatch.")
                    } else {
                        Text("Your order has been received at Manas Vihar Pharmacy for fast dispatch.")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    confirmedOrderId = null
                    onViewOrders()
                }) {
                    Text("Track Order")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmedOrderId = null }) {
                    Text("Continue")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Cart & Checkout (${cartItems.sumOf { it.quantity }})") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (cartItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    icon = Icons.Filled.ShoppingCart,
                    title = "Your pharmacy cart is empty",
                    subtitle = "Add medicines, supplements, or healthcare devices to begin checkout.",
                    actionLabel = "Browse Medicine Store",
                    onAction = onBrowseStore,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(cartItems, key = { it.medicineId }) { item ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PharmacyImage(
                                imageData = item.imageData,
                                category = "Tablets",
                                contentDescription = item.medicineName,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(MaterialTheme.shapes.small)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.medicineName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${item.brandName} • ${item.strength}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (item.prescriptionRequired) {
                                    Text(
                                        "Rx Required",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                                Text(
                                    formatInr(item.sellingPrice * item.quantity),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onUpdateQty(item.medicineId, item.quantity - 1) },
                                    modifier = Modifier.testTag("cart_dec_${item.medicineId}")
                                ) {
                                    Icon(
                                        if (item.quantity <= 1) Icons.Filled.Delete else Icons.Filled.Remove,
                                        contentDescription = "Decrease quantity"
                                    )
                                }
                                Text(
                                    item.quantity.toString(),
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                IconButton(
                                    onClick = { onUpdateQty(item.medicineId, item.quantity + 1) },
                                    modifier = Modifier.testTag("cart_inc_${item.medicineId}")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Increase quantity")
                                }
                            }
                        }
                    }
                }

                // Coupon Section
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Apply Coupon Code", style = MaterialTheme.typography.titleMedium)
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = couponInput,
                                    onValueChange = { couponInput = it.uppercase() },
                                    placeholder = { Text("Enter code e.g. MANAS15") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("coupon_input")
                                )
                                if (appliedCoupon != null) {
                                    OutlinedButton(onClick = {
                                        onClearCoupon()
                                        couponInput = ""
                                    }) {
                                        Text("Remove")
                                    }
                                } else {
                                    Button(
                                        onClick = { onApplyCoupon(couponInput, subtotal) },
                                        modifier = Modifier.testTag("apply_coupon_button")
                                    ) {
                                        Text("Apply")
                                    }
                                }
                            }
                            if (activeCoupons.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(activeCoupons, key = { it.id }) { coupon ->
                                        FilterChip(
                                            selected = appliedCoupon?.code == coupon.code,
                                            onClick = {
                                                couponInput = coupon.code
                                                onApplyCoupon(coupon.code, subtotal)
                                            },
                                            label = { Text("${coupon.code} (${coupon.discountPercent}% off)") }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Mandatory Prescription Gate for Rx Items
                if (hasRxItems) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "Prescription Required for Rx Items",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Text(
                                    "Select an uploaded prescription or attach a clear photo of your doctor's prescription.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                prescriptions.forEach { rx ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedPrescriptionId = rx.id }
                                    ) {
                                        RadioButton(
                                            selected = selectedPrescriptionId == rx.id,
                                            onClick = { selectedPrescriptionId = rx.id }
                                        )
                                        Column {
                                            Text(rx.patientName, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                PrescriptionStatus.fromRaw(rx.status).label,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        rxPhotoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.testTag("checkout_upload_rx_button")
                                ) {
                                    Icon(Icons.Filled.UploadFile, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Attach New Prescription Photo")
                                }
                            }
                        }
                    }
                }

                // Delivery Details
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Delivery Details", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(
                                value = customerName,
                                onValueChange = { customerName = it },
                                label = { Text("Recipient Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = customerPhone,
                                onValueChange = { customerPhone = it },
                                label = { Text("Mobile Number") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = deliveryAddress,
                                onValueChange = { deliveryAddress = it },
                                label = { Text("Full Delivery Address") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2
                            )
                            val saved = userProfile?.savedAddresses ?: emptyList()
                            if (saved.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(saved) { addr ->
                                        FilterChip(
                                            selected = deliveryAddress == addr,
                                            onClick = { deliveryAddress = addr },
                                            label = { Text(addr.take(28)) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Payment Method
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Payment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Payment Method", style = MaterialTheme.typography.titleMedium)
                            }
                            PaymentMethod.entries.forEach { method ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedPayment = method }
                                ) {
                                    RadioButton(
                                        selected = selectedPayment == method,
                                        onClick = { selectedPayment = method }
                                    )
                                    Text(method.label, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }

                // Bill Summary & Checkout CTA
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Bill Summary", style = MaterialTheme.typography.titleMedium)
                            SummaryRow("Item Subtotal", formatInr(subtotal))
                            if (discount > 0) {
                                SummaryRow("Coupon Discount (${appliedCoupon?.code})", "- ${formatInr(discount)}", highlight = true)
                            }
                            SummaryRow(
                                "Delivery Charges",
                                if (deliveryFee == 0.0) "FREE" else formatInr(deliveryFee),
                                highlight = deliveryFee == 0.0
                            )
                            HorizontalDivider()
                            SummaryRow("Total Payable", formatInr(grandTotal), bold = true)
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = {
                                    onPlaceOrder(
                                        customerName,
                                        customerPhone,
                                        deliveryAddress,
                                        selectedPayment.name,
                                        selectedPrescriptionId
                                    ) { orderId ->
                                        confirmedOrderId = orderId
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("place_order_button"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Text(
                                    text = if (selectedPayment == PaymentMethod.COD) {
                                        "Place COD Order • ${formatInr(grandTotal)}"
                                    } else {
                                        "Pay & Place Order • ${formatInr(grandTotal)}"
                                    },
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    bold: Boolean = false,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = when {
                highlight -> MaterialTheme.colorScheme.primary
                bold -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
            },
            fontWeight = if (bold || highlight) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen(
    orders: List<Order>,
    onBack: () -> Unit,
    onCancelOrder: (String) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Orders & Live Tracking") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (orders.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    icon = Icons.Filled.ShoppingCart,
                    title = "No orders placed yet",
                    subtitle = "Your medicine orders, invoices, and real-time delivery status will appear here.",
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(orders, key = { it.id }) { order ->
                    val status = OrderStatus.fromRaw(order.orderStatus)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Order #${order.id.take(8).uppercase()}",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                StatusPill(
                                    label = status.label,
                                    containerColor = when (status) {
                                        OrderStatus.DELIVERED -> MaterialTheme.colorScheme.primaryContainer
                                        OrderStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer
                                        else -> MaterialTheme.colorScheme.secondaryContainer
                                    },
                                    contentColor = when (status) {
                                        OrderStatus.DELIVERED -> MaterialTheme.colorScheme.onPrimaryContainer
                                        OrderStatus.CANCELLED -> MaterialTheme.colorScheme.onErrorContainer
                                        else -> MaterialTheme.colorScheme.onSecondaryContainer
                                    }
                                )
                            }

                            order.items.forEach { item ->
                                Text(
                                    "• ${item.name} × ${item.quantity} (${formatInr(item.unitPrice * item.quantity)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            OrderTrackingStepper(status = status)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Total: ${formatInr(order.totalAmount)} • ${order.paymentMethod}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (status == OrderStatus.PLACED || status == OrderStatus.PHARMACIST_VERIFYING) {
                                    TextButton(onClick = { onCancelOrder(order.id) }) {
                                        Text("Cancel", color = MaterialTheme.colorScheme.error)
                                    }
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
private fun OrderTrackingStepper(status: OrderStatus) {
    if (status == OrderStatus.CANCELLED) return
    val steps = listOf(
        OrderStatus.PLACED,
        OrderStatus.CONFIRMED,
        OrderStatus.PACKED,
        OrderStatus.OUT_FOR_DELIVERY,
        OrderStatus.DELIVERED
    )
    val activeIdx = when (status) {
        OrderStatus.PLACED, OrderStatus.PHARMACIST_VERIFYING -> 0
        OrderStatus.CONFIRMED -> 1
        OrderStatus.PACKED -> 2
        OrderStatus.OUT_FOR_DELIVERY -> 3
        OrderStatus.DELIVERED -> 4
        OrderStatus.CANCELLED -> 0
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        steps.forEachIndexed { idx, step ->
            val reached = idx <= activeIdx
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (reached) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline
                        )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = when (step) {
                        OrderStatus.PLACED -> "Placed"
                        OrderStatus.CONFIRMED -> "Confirmed"
                        OrderStatus.PACKED -> "Packed"
                        OrderStatus.OUT_FOR_DELIVERY -> "Dispatch"
                        OrderStatus.DELIVERED -> "Delivered"
                        else -> ""
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (reached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
