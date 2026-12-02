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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ChatMessage
import com.example.data.model.ChatThread
import com.example.data.model.Coupon
import com.example.data.model.Offer
import com.example.data.model.OfferType
import com.example.data.model.Order
import com.example.data.model.UiState
import com.example.ui.util.PharmacyImage
import com.example.ui.util.encodeUriToCompressedBase64
import com.example.ui.util.formatInr
import com.example.ui.util.openWhatsAppSupport

@Composable
fun OffersScreen(
    offersState: UiState<List<Offer>>,
    couponsState: UiState<List<Coupon>>,
    onCopyCoupon: (String) -> Unit,
    onShopNow: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf<OfferType?>(null) }
    val clipboard = LocalClipboardManager.current

    val offers = ((offersState as? UiState.Success)?.data ?: emptyList())
        .filter { it.active && (selectedFilter == null || it.offerType == selectedFilter!!.name) }
    val coupons = ((couponsState as? UiState.Success)?.data ?: emptyList()).filter { it.active }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "Exclusive Pharmacy Deals",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Save on daily prescriptions, combos, festival health packs & healthcare devices.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedFilter == null,
                        onClick = { selectedFilter = null },
                        label = { Text("All Offers") }
                    )
                }
                items(OfferType.entries) { type ->
                    FilterChip(
                        selected = selectedFilter == type,
                        onClick = { selectedFilter = type },
                        label = { Text(type.label) }
                    )
                }
            }
        }

        if (coupons.isNotEmpty()) {
            item {
                Text("Active Coupon Codes", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(coupons, key = { it.id }) { coupon ->
                        Card(
                            modifier = Modifier.width(230.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = coupon.code,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(coupon.code))
                                            onCopyCoupon("Copied ${coupon.code} to clipboard")
                                        }
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy coupon")
                                    }
                                }
                                Text(coupon.description, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "Min order: ${formatInr(coupon.minOrderAmount)} • Max save: ${formatInr(coupon.maxDiscountAmount)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Promotions & Combos", style = MaterialTheme.typography.titleLarge)
        }

        if (offers.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.LocalOffer,
                    title = "No offers in this category",
                    subtitle = "Switch filters or check back soon for new Manas Vihar Pharmacy deals."
                )
            }
        } else {
            items(offers, key = { it.id }) { offer ->
                val type = OfferType.fromRaw(offer.offerType)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                label = type.label,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            StatusPill(
                                label = offer.discountLabel,
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            )
                        }
                        Text(offer.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            offer.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                offer.validUntilText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!offer.couponCode.isNullOrBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(offer.couponCode))
                                            onCopyCoupon("Copied ${offer.couponCode}")
                                        }
                                    ) {
                                        Text("Copy ${offer.couponCode}")
                                    }
                                }
                                Button(onClick = onShopNow) {
                                    Text("Shop")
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
fun ChatSupportScreen(
    chatThread: ChatThread?,
    messages: List<ChatMessage>,
    userOrders: List<Order>,
    onSendMessage: (text: String, messageType: String, imageData: String?, orderId: String?) -> Unit
) {
    val context = LocalContext.current
    var messageInput by remember { mutableStateOf("") }
    var showOrderMenu by remember { mutableStateOf(false) }

    val medPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            encodeUriToCompressedBase64(context, uri)?.let { encoded ->
                onSendMessage("Shared a medicine photo for check", "IMAGE", encoded, null)
            }
        }
    }

    val rxPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            encodeUriToCompressedBase64(context, uri)?.let { encoded ->
                onSendMessage("Uploaded prescription via live support", "PRESCRIPTION", encoded, null)
            }
        }
    }

    val isOnline = chatThread?.supportOnline ?: true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Support Status Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.SupportAgent,
                                contentDescription = "Pharmacy Support",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Manas Vihar Pharmacist Desk", style = MaterialTheme.typography.titleMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (isOnline) Color(0xFF16A34A) else Color(0xFF9CA3AF))
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (isOnline) "Online • Avg reply < 3 mins" else "Offline • Leave a message",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { openWhatsAppSupport(context) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF128C7E)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("whatsapp_support_button")
                    ) {
                        Text("WhatsApp", style = MaterialTheme.typography.labelMedium)
                    }
                }

                // Quick Action Pills: Photo / Prescription / Order Query
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        OutlinedButton(
                            onClick = {
                                medPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Medicine Photo")
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = {
                                rxPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Upload Rx")
                        }
                    }
                    item {
                        Box {
                            OutlinedButton(onClick = { showOrderMenu = true }) {
                                Icon(Icons.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Order Query")
                            }
                            DropdownMenu(expanded = showOrderMenu, onDismissRequest = { showOrderMenu = false }) {
                                if (userOrders.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("Ask about delivery timing") },
                                        onClick = {
                                            showOrderMenu = false
                                            onSendMessage("Hi, what are your delivery timings today?", "ORDER_QUERY", null, null)
                                        }
                                    )
                                } else {
                                    userOrders.take(5).forEach { ord ->
                                        DropdownMenuItem(
                                            text = { Text("Order #${ord.id.take(8).uppercase()} (${ord.orderStatus})") },
                                            onClick = {
                                                showOrderMenu = false
                                                onSendMessage(
                                                    "Query regarding Order #${ord.id.take(8).uppercase()} (${ord.orderStatus})",
                                                    "ORDER_QUERY",
                                                    null,
                                                    ord.id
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

        // Chat History
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.SupportAgent,
                        title = "Start a conversation with our Pharmacist",
                        subtitle = "Ask about medicine availability, upload a prescription, share a medicine photo, or track an order."
                    )
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    val isMe = msg.senderRole == "customer"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (isMe) 16.dp else 4.dp,
                                bottomEnd = if (isMe) 4.dp else 16.dp
                            ),
                            tonalElevation = if (isMe) 0.dp else 2.dp,
                            modifier = Modifier.widthIn(max = 290.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (isMe) "You" else msg.senderName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMe) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.primary
                                )
                                if (!msg.imageData.isNullOrBlank()) {
                                    PharmacyImage(
                                        imageData = msg.imageData,
                                        category = "Tablets",
                                        contentDescription = "Chat attachment",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp)
                                            .clip(MaterialTheme.shapes.small)
                                    )
                                }
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isMe) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Message Composer
        Surface(tonalElevation = 4.dp, color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = messageInput,
                    onValueChange = { messageInput = it },
                    placeholder = { Text("Type your query to pharmacist...") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (messageInput.isNotBlank()) {
                            onSendMessage(messageInput, "TEXT", null, null)
                            messageInput = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("chat_send_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = Color.White
                    )
                }
            }
        }
    }
}
