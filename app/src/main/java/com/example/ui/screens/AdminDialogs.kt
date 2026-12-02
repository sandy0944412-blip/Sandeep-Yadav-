package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ChatMessage
import com.example.data.model.ChatThread
import com.example.data.model.Coupon
import com.example.data.model.Medicine
import com.example.data.model.Offer
import com.example.data.model.OfferType
import com.example.data.model.PHARMACY_CATEGORIES
import com.example.data.model.PromoBanner
import com.example.ui.util.encodeUriToCompressedBase64
import kotlinx.coroutines.flow.Flow

@Composable
fun MedicineEditorDialog(
    initial: Medicine?,
    onDismiss: () -> Unit,
    onSave: (Medicine) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var brandName by remember { mutableStateOf(initial?.brandName ?: "") }
    var manufacturer by remember { mutableStateOf(initial?.manufacturer ?: "") }
    var composition by remember { mutableStateOf(initial?.composition ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: PHARMACY_CATEGORIES.first()) }
    var showCatMenu by remember { mutableStateOf(false) }
    var strength by remember { mutableStateOf(initial?.strength ?: "") }
    var packSize by remember { mutableStateOf(initial?.packSize ?: "") }
    var mrpText by remember { mutableStateOf(initial?.mrp?.toString() ?: "") }
    var priceText by remember { mutableStateOf(initial?.sellingPrice?.toString() ?: "") }
    var stockText by remember { mutableStateOf(initial?.stockQuantity?.toString() ?: "50") }
    var rxRequired by remember { mutableStateOf(initial?.prescriptionRequired ?: false) }
    var popular by remember { mutableStateOf(initial?.popular ?: true) }
    var featured by remember { mutableStateOf(initial?.featured ?: false) }
    var imageData by remember { mutableStateOf(initial?.imageData) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            encodeUriToCompressedBase64(context, uri)?.let { imageData = it }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add New Medicine" else "Edit Medicine") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Medicine Name*") }, singleLine = true)
                OutlinedTextField(value = brandName, onValueChange = { brandName = it }, label = { Text("Brand Name*") }, singleLine = true)
                OutlinedTextField(value = manufacturer, onValueChange = { manufacturer = it }, label = { Text("Manufacturer*") }, singleLine = true)
                OutlinedTextField(value = composition, onValueChange = { composition = it }, label = { Text("Composition*") }, singleLine = true)
                Box {
                    OutlinedButton(onClick = { showCatMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Category: $category")
                    }
                    DropdownMenu(expanded = showCatMenu, onDismissRequest = { showCatMenu = false }) {
                        PHARMACY_CATEGORIES.forEach { cat ->
                            DropdownMenuItem(text = { Text(cat) }, onClick = { category = cat; showCatMenu = false })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = strength, onValueChange = { strength = it }, label = { Text("Strength") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = packSize, onValueChange = { packSize = it }, label = { Text("Pack Size") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = mrpText, onValueChange = { mrpText = it }, label = { Text("MRP ₹*") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = priceText, onValueChange = { priceText = it }, label = { Text("Price ₹*") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = stockText, onValueChange = { stockText = it }, label = { Text("Stock Quantity") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2)
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (!imageData.isNullOrBlank()) "Photo Attached ✓" else "Upload Medicine Photo")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = rxRequired, onCheckedChange = { rxRequired = it })
                    Text("Prescription Required (Rx)")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = popular, onCheckedChange = { popular = it })
                    Text("Show in Popular")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = featured, onCheckedChange = { featured = it })
                    Text("Featured Healthcare")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val mrp = mrpText.toDoubleOrNull() ?: 100.0
                val price = (priceText.toDoubleOrNull() ?: mrp).coerceAtMost(mrp)
                val stock = stockText.toLongOrNull() ?: 0L
                onSave(
                    (initial ?: Medicine()).copy(
                        name = name,
                        brandName = brandName,
                        manufacturer = manufacturer,
                        composition = composition,
                        description = description,
                        category = category,
                        strength = strength,
                        packSize = packSize,
                        mrp = mrp,
                        sellingPrice = price,
                        stockQuantity = stock,
                        prescriptionRequired = rxRequired,
                        popular = popular,
                        featured = featured,
                        recentlyAdded = initial == null || initial.recentlyAdded,
                        imageData = imageData ?: "cat:$category"
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun OfferEditorDialog(
    initial: Offer?,
    onDismiss: () -> Unit,
    onSave: (Offer) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var subtitle by remember { mutableStateOf(initial?.subtitle ?: "") }
    var discountLabel by remember { mutableStateOf(initial?.discountLabel ?: "15% OFF") }
    var couponCode by remember { mutableStateOf(initial?.couponCode ?: "") }
    var validUntil by remember { mutableStateOf(initial?.validUntilText ?: "Limited Time") }
    var offerType by remember { mutableStateOf(OfferType.fromRaw(initial?.offerType ?: OfferType.TODAY_SPECIAL.name)) }
    var showMenu by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Create Offer" else "Edit Offer") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Offer Title*") }, singleLine = true)
                OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Subtitle*") }, minLines = 2)
                Box {
                    OutlinedButton(onClick = { showMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Type: ${offerType.label}")
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        OfferType.entries.forEach { type ->
                            DropdownMenuItem(text = { Text(type.label) }, onClick = { offerType = type; showMenu = false })
                        }
                    }
                }
                OutlinedTextField(value = discountLabel, onValueChange = { discountLabel = it }, label = { Text("Badge Label (e.g. 20% OFF)") }, singleLine = true)
                OutlinedTextField(value = couponCode, onValueChange = { couponCode = it.uppercase() }, label = { Text("Coupon Code (Optional)") }, singleLine = true)
                OutlinedTextField(value = validUntil, onValueChange = { validUntil = it }, label = { Text("Validity Text") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    Text("Active")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    (initial ?: Offer()).copy(
                        title = title,
                        subtitle = subtitle,
                        offerType = offerType.name,
                        discountLabel = discountLabel,
                        couponCode = couponCode.ifBlank { null },
                        validUntilText = validUntil,
                        active = active
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun CouponEditorDialog(
    initial: Coupon?,
    onDismiss: () -> Unit,
    onSave: (Coupon) -> Unit
) {
    var code by remember { mutableStateOf(initial?.code ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var percentText by remember { mutableStateOf(initial?.discountPercent?.toString() ?: "15") }
    var maxDiscText by remember { mutableStateOf(initial?.maxDiscountAmount?.toString() ?: "150") }
    var minOrderText by remember { mutableStateOf(initial?.minOrderAmount?.toString() ?: "299") }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Create Coupon" else "Edit Coupon") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = code, onValueChange = { code = it.uppercase() }, label = { Text("Coupon Code*") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description*") }, minLines = 2)
                OutlinedTextField(value = percentText, onValueChange = { percentText = it }, label = { Text("Discount % (1–90)") }, singleLine = true)
                OutlinedTextField(value = maxDiscText, onValueChange = { maxDiscText = it }, label = { Text("Max Discount ₹") }, singleLine = true)
                OutlinedTextField(value = minOrderText, onValueChange = { minOrderText = it }, label = { Text("Min Order ₹") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    Text("Active")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    (initial ?: Coupon()).copy(
                        code = code,
                        description = description,
                        discountPercent = percentText.toLongOrNull() ?: 10L,
                        maxDiscountAmount = maxDiscText.toDoubleOrNull() ?: 100.0,
                        minOrderAmount = minOrderText.toDoubleOrNull() ?: 199.0,
                        active = active
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun BannerEditorDialog(
    initial: PromoBanner?,
    onDismiss: () -> Unit,
    onSave: (PromoBanner) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var subtitle by remember { mutableStateOf(initial?.subtitle ?: "") }
    var badge by remember { mutableStateOf(initial?.badgeText ?: "PHARMACY DEAL") }
    var cta by remember { mutableStateOf(initial?.ctaText ?: "Shop Now") }
    var imageData by remember { mutableStateOf(initial?.imageData ?: "res:img_banner_wellness") }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            encodeUriToCompressedBase64(context, uri)?.let { imageData = it }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Promotional Banner" else "Edit Banner") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Headline*") }, singleLine = true)
                OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Subtitle*") }, minLines = 2)
                OutlinedTextField(value = badge, onValueChange = { badge = it }, label = { Text("Badge Text") }, singleLine = true)
                OutlinedTextField(value = cta, onValueChange = { cta = it }, label = { Text("CTA Button Text") }, singleLine = true)
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Upload Custom Banner Image")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    Text("Active")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    (initial ?: PromoBanner()).copy(
                        title = title,
                        subtitle = subtitle,
                        badgeText = badge,
                        ctaText = cta,
                        imageData = imageData,
                        active = active
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AdminChatThreadDialog(
    thread: ChatThread,
    messagesFlow: Flow<List<ChatMessage>>,
    onSendReply: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val messages by messagesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var replyText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Chat: ${thread.customerName}") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        val isAdminMsg = msg.senderRole == "admin"
                        Surface(
                            color = if (isAdminMsg) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    msg.senderName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isAdminMsg) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    msg.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isAdminMsg) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        placeholder = { Text("Reply as pharmacist...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        if (replyText.isNotBlank()) {
                            onSendReply(replyText)
                            replyText = ""
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send Reply")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
