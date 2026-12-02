package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppNotification
import com.example.data.model.COMPLAINT_CATEGORIES
import com.example.data.model.Complaint
import com.example.data.model.ComplaintStatus
import com.example.data.model.Prescription
import com.example.data.model.PrescriptionStatus
import com.example.data.model.UserProfile
import com.example.ui.util.PharmacyImage
import com.example.ui.util.encodeUriToCompressedBase64
import com.example.ui.util.openPharmacyDialer
import com.example.ui.util.openPharmacyMap
import com.example.ui.util.openWhatsAppSupport

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComplaintsScreen(
    userProfile: UserProfile?,
    complaints: List<Complaint>,
    onBack: () -> Unit,
    onSubmitComplaint: (
        name: String,
        mobile: String,
        orderId: String,
        category: String,
        description: String,
        suggestion: String,
        rating: Long,
        imageData: String?,
        onSuccess: () -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    var name by remember(userProfile?.name) { mutableStateOf(userProfile?.name ?: "") }
    var mobile by remember(userProfile?.phone) { mutableStateOf(userProfile?.phone ?: "") }
    var orderId by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(COMPLAINT_CATEGORIES.first()) }
    var showCatMenu by remember { mutableStateOf(false) }
    var description by remember { mutableStateOf("") }
    var suggestion by remember { mutableStateOf("") }
    var rating by remember { mutableLongStateOf(5L) }
    var photoBase64 by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            photoBase64 = encodeUriToCompressedBase64(context, uri)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Complaints & Feedback") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Submit Complaint or Suggestion", style = MaterialTheme.typography.titleLarge)
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Customer Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = mobile,
                            onValueChange = { mobile = it },
                            label = { Text("Mobile Number") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = orderId,
                            onValueChange = { orderId = it },
                            label = { Text("Order ID (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Box {
                            OutlinedButton(
                                onClick = { showCatMenu = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Category: $category")
                            }
                            DropdownMenu(expanded = showCatMenu, onDismissRequest = { showCatMenu = false }) {
                                COMPLAINT_CATEGORIES.forEach { cat ->
                                    DropdownMenuItem(
                                        text = { Text(cat) },
                                        onClick = {
                                            category = cat
                                            showCatMenu = false
                                        }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Complaint Description") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("complaint_desc_input")
                        )
                        OutlinedTextField(
                            value = suggestion,
                            onValueChange = { suggestion = it },
                            label = { Text("Suggestion (Optional)") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Experience Rating:", style = MaterialTheme.typography.labelLarge)
                            Spacer(modifier = Modifier.width(8.dp))
                            (1..5).forEach { star ->
                                IconButton(
                                    onClick = { rating = star.toLong() },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = if (star <= rating) Icons.Filled.Star else Icons.Filled.StarBorder,
                                        contentDescription = "$star stars",
                                        tint = Color(0xFFF59E0B)
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (photoBase64 != null) "Photo Attached ✓" else "Upload Photo")
                            }
                        }

                        Button(
                            onClick = {
                                onSubmitComplaint(name, mobile, orderId, category, description, suggestion, rating, photoBase64) {
                                    description = ""
                                    suggestion = ""
                                    orderId = ""
                                    photoBase64 = null
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("submit_complaint_button")
                        ) {
                            Text("Submit Complaint")
                        }
                    }
                }
            }

            item {
                Text("My Complaint Tracking (${complaints.size})", style = MaterialTheme.typography.titleLarge)
            }

            if (complaints.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Feedback,
                        title = "No complaints filed",
                        subtitle = "Any feedback or service tickets you raise can be tracked live here."
                    )
                }
            } else {
                items(complaints, key = { it.id }) { item ->
                    val status = ComplaintStatus.fromRaw(item.status)
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(item.category, style = MaterialTheme.typography.titleMedium)
                                StatusPill(
                                    label = status.label,
                                    containerColor = when (status) {
                                        ComplaintStatus.RESOLVED -> MaterialTheme.colorScheme.primaryContainer
                                        ComplaintStatus.IN_PROGRESS -> MaterialTheme.colorScheme.tertiaryContainer
                                        ComplaintStatus.PENDING -> MaterialTheme.colorScheme.secondaryContainer
                                    },
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(item.description, style = MaterialTheme.typography.bodyMedium)
                            if (!item.adminResponse.isNullOrBlank()) {
                                Text(
                                    "Pharmacy Response: ${item.adminResponse}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrescriptionsScreen(
    prescriptions: List<Prescription>,
    userProfile: UserProfile?,
    onBack: () -> Unit,
    onUploadPrescription: (String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    var patientName by remember(userProfile?.name) { mutableStateOf(userProfile?.name ?: "") }
    var doctorName by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var rxBase64 by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            rxBase64 = encodeUriToCompressedBase64(context, uri)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Prescriptions") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_prescription_care),
                            contentDescription = "Prescription verification",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(MaterialTheme.shapes.medium)
                        )
                        Text("Upload Valid Prescription", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Our registered pharmacist verifies every Schedule H/H1 prescription before medicine dispatch.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = patientName,
                            onValueChange = { patientName = it },
                            label = { Text("Patient Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = doctorName,
                            onValueChange = { doctorName = it },
                            label = { Text("Doctor / Clinic Name (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Dosage / Duration Notes (Optional)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.fillMaxWidth().testTag("pick_rx_photo_button")
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (rxBase64 != null) "Prescription Image Selected ✓" else "Select Prescription Photo")
                        }
                        Button(
                            onClick = {
                                val img = rxBase64 ?: return@Button
                                onUploadPrescription(patientName, doctorName, notes, img)
                                rxBase64 = null
                                doctorName = ""
                                notes = ""
                            },
                            enabled = rxBase64 != null && patientName.trim().length >= 2,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("upload_rx_submit_button")
                        ) {
                            Text("Submit for Pharmacist Review")
                        }
                    }
                }
            }

            item {
                Text("Uploaded Prescriptions (${prescriptions.size})", style = MaterialTheme.typography.titleLarge)
            }

            items(prescriptions, key = { it.id }) { rx ->
                val status = PrescriptionStatus.fromRaw(rx.status)
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PharmacyImage(
                            imageData = rx.imageData,
                            category = "Healthcare Products",
                            contentDescription = rx.patientName,
                            modifier = Modifier.size(72.dp).clip(MaterialTheme.shapes.small)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(rx.patientName, style = MaterialTheme.typography.titleMedium)
                            if (!rx.doctorName.isNullOrBlank()) {
                                Text("Dr. ${rx.doctorName}", style = MaterialTheme.typography.bodySmall)
                            }
                            StatusPill(
                                label = status.label,
                                containerColor = when (status) {
                                    PrescriptionStatus.VERIFIED -> MaterialTheme.colorScheme.primaryContainer
                                    PrescriptionStatus.REJECTED -> MaterialTheme.colorScheme.errorContainer
                                    PrescriptionStatus.PENDING_VERIFICATION -> MaterialTheme.colorScheme.tertiaryContainer
                                },
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                            if (!rx.pharmacistNotes.isNullOrBlank()) {
                                Text("Pharmacist: ${rx.pharmacistNotes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutUsScreen(onBack: () -> Unit, onOpenChat: () -> Unit) {
    val context = LocalContext.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("About Manas Vihar Pharmacy") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                    Text(
                        stringResource(R.string.brand_name_upper),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        stringResource(R.string.brand_tagline),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            Image(
                painter = painterResource(id = R.drawable.img_pharmacy_storefront),
                contentDescription = "Manas Vihar Pharmacy storefront",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(190.dp).clip(MaterialTheme.shapes.large)
            )

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("About Our Pharmacy", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Manas Vihar Pharmacy is a licensed community pharmacy dedicated to delivering genuine, temperature-monitored medicines, wellness supplements, and healthcare equipment with compassionate pharmacist guidance.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    HorizontalDivider()
                    Text("Our Services", style = MaterialTheme.typography.titleMedium)
                    Text("• Prescription Verification & Dispensing under Indian Drugs & Cosmetics Laws\n• Same-Day Doorstep Delivery & Cold-Chain Insulin Care\n• Live Pharmacist Consultation & WhatsApp Medicine Refills\n• Chronic Care, Baby Care, Personal Care & Diagnostic Devices", style = MaterialTheme.typography.bodyMedium)
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Contact, Address & Hours", style = MaterialTheme.typography.titleLarge)
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.store_address), style = MaterialTheme.typography.bodyMedium)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.store_hours), style = MaterialTheme.typography.bodyMedium)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Call, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("${stringResource(R.string.store_phone)} • ${stringResource(R.string.store_email)}", style = MaterialTheme.typography.bodyMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { openPharmacyMap(context) }, modifier = Modifier.weight(1f)) {
                            Text("Google Maps")
                        }
                        OutlinedButton(onClick = { openPharmacyDialer(context) }, modifier = Modifier.weight(1f)) {
                            Text("Call Store")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = onOpenChat, modifier = Modifier.weight(1f)) {
                            Text("Live Chat")
                        }
                        Button(
                            onClick = { openWhatsAppSupport(context) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF128C7E)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("WhatsApp")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Notifications") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (notifications.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                EmptyStateCard(
                    icon = Icons.Filled.Notifications,
                    title = "You're all caught up",
                    subtitle = "Order alerts, pharmacist updates, and new offer announcements will appear here.",
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(notifications, key = { it.id }) { notif ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatusPill(
                                label = notif.type,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(notif.title, style = MaterialTheme.typography.titleMedium)
                            Text(notif.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalAndHelpScreen(
    title: String,
    contentBody: String,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Text(
                    text = contentBody,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(18.dp)
                )
            }
        }
    }
}
