package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.firebase.BOOTSTRAP_ADMIN_EMAIL
import com.example.data.firebase.signOutUser
import com.example.data.model.Medicine
import com.example.data.model.UserProfile
import com.example.ui.util.formatInr

@Composable
fun ProfileScreen(
    userProfile: UserProfile?,
    fallbackName: String,
    fallbackEmail: String,
    isAdmin: Boolean,
    ordersCount: Int,
    prescriptionsCount: Int,
    complaintsCount: Int,
    notificationsCount: Int,
    wishlistedMedicines: List<Medicine>,
    onUpdateProfile: (String, String, String, List<String>) -> Unit,
    onOpenOrders: () -> Unit,
    onOpenPrescriptions: () -> Unit,
    onOpenComplaints: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenMedicineDetail: (String) -> Unit,
    onAddToCart: (Medicine) -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onLoggedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showEditDialog by remember { mutableStateOf(false) }
    var showAddAddressDialog by remember { mutableStateOf(false) }
    var showAdminInfoDialog by remember { mutableStateOf(false) }

    val displayName = userProfile?.name?.ifBlank { fallbackName } ?: fallbackName.ifBlank { "Customer" }
    val displayEmail = userProfile?.email?.ifBlank { fallbackEmail } ?: fallbackEmail
    val displayPhone = userProfile?.phone?.takeIf { it.isNotBlank() } ?: "Tap Edit to add mobile number"
    val savedAddresses = userProfile?.savedAddresses ?: emptyList()

    if (showEditDialog) {
        var nameInput by remember { mutableStateOf(displayName) }
        var phoneInput by remember { mutableStateOf(userProfile?.phone ?: "") }
        var addrInput by remember { mutableStateOf(userProfile?.defaultAddress ?: "") }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text("Full Name") }, singleLine = true)
                    OutlinedTextField(value = phoneInput, onValueChange = { phoneInput = it }, label = { Text("Mobile Number") }, singleLine = true)
                    OutlinedTextField(value = addrInput, onValueChange = { addrInput = it }, label = { Text("Default Delivery Address") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val updatedList = (listOf(addrInput.trim()) + savedAddresses).filter { it.isNotBlank() }.distinct().take(10)
                    onUpdateProfile(nameInput, phoneInput, addrInput, updatedList)
                    showEditDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAddAddressDialog) {
        var newAddr by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddAddressDialog = false },
            title = { Text("Add Delivery Address") },
            text = {
                OutlinedTextField(
                    value = newAddr,
                    onValueChange = { newAddr = it },
                    label = { Text("House No, Street, Landmark, PIN") },
                    minLines = 2
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (newAddr.trim().length >= 5) {
                        val updated = (savedAddresses + newAddr.trim()).distinct().take(10)
                        onUpdateProfile(displayName, userProfile?.phone ?: "", newAddr.trim(), updated)
                    }
                    showAddAddressDialog = false
                }) { Text("Save Address") }
            },
            dismissButton = {
                TextButton(onClick = { showAddAddressDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAdminInfoDialog) {
        AlertDialog(
            onDismissRequest = { showAdminInfoDialog = false },
            title = { Text("Pharmacy Admin Access") },
            text = {
                Text("Admin Portal is restricted to verified pharmacy owner accounts ($BOOTSTRAP_ADMIN_EMAIL or UIDs provisioned in Firestore /admins).")
            },
            confirmButton = {
                TextButton(onClick = { showAdminInfoDialog = false }) { Text("OK") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Profile Header
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Person,
                            contentDescription = "Avatar",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(displayName, style = MaterialTheme.typography.titleLarge)
                        Text(displayEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(displayPhone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("edit_profile_button")) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit profile")
                    }
                }
            }
        }

        // Admin Portal Banner
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isAdmin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (isAdmin) onOpenAdminDashboard() else showAdminInfoDialog = true
                    }
                    .testTag("profile_admin_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.AdminPanelSettings,
                        contentDescription = null,
                        tint = if (isAdmin) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isAdmin) "Open Pharmacy Admin Dashboard" else "Pharmacy Admin Portal",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isAdmin) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            if (isAdmin) "Manage inventory, orders, Rx approvals, offers & live chats"
                            else "Authorized owner access only",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isAdmin) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = if (isAdmin) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Quick Links
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column {
                    ProfileMenuRow(Icons.Filled.ReceiptLong, "My Orders", "$ordersCount total orders", onOpenOrders)
                    HorizontalDivider()
                    ProfileMenuRow(Icons.Filled.UploadFile, "My Prescriptions", "$prescriptionsCount uploaded", onOpenPrescriptions)
                    HorizontalDivider()
                    ProfileMenuRow(Icons.Filled.Feedback, "My Complaints & Feedback", "$complaintsCount submitted", onOpenComplaints)
                    HorizontalDivider()
                    ProfileMenuRow(Icons.Filled.Notifications, "Notifications", "$notificationsCount alerts", onOpenNotifications)
                }
            }
        }

        // Saved Addresses
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Saved Addresses", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { showAddAddressDialog = true }) {
                            Text("+ Add New")
                        }
                    }
                    if (savedAddresses.isEmpty()) {
                        Text("No saved addresses yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        savedAddresses.forEach { address ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onUpdateProfile(displayName, userProfile?.phone ?: "", address, savedAddresses)
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = address,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (address == userProfile?.defaultAddress) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Wishlist
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("My Wishlist (${wishlistedMedicines.size})", style = MaterialTheme.typography.titleLarge)
            }
        }

        if (wishlistedMedicines.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Text(
                        "Tap the heart icon on any medicine to save it here for quick reordering.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(wishlistedMedicines, key = { it.id }) { med ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.clickable { onOpenMedicineDetail(med.id) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(med.name, style = MaterialTheme.typography.titleSmall)
                            Text("${formatInr(med.sellingPrice)} • ${med.packSize}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                        OutlinedButton(onClick = { onAddToCart(med) }) {
                            Text("Add to Cart")
                        }
                    }
                }
            }
        }

        // Logout
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = {
                    signOutUser(credentialManager, scope, onSignOutComplete = onLoggedOut)
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("logout_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Logout")
            }
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
