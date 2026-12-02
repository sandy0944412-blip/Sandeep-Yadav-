package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Medicine
import com.example.data.model.Offer
import com.example.data.model.PHARMACY_CATEGORIES
import com.example.data.model.PromoBanner
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.util.PharmacyImage
import com.example.ui.util.categoryIcon

@Composable
fun HomeScreen(
    medicinesState: UiState<List<Medicine>>,
    offersState: UiState<List<Offer>>,
    bannersState: UiState<List<PromoBanner>>,
    userProfile: UserProfile?,
    cartCount: Int,
    notificationCount: Int,
    onOpenDrawer: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenCart: () -> Unit,
    onOpenSearch: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onOpenMedicineDetail: (String) -> Unit,
    onAddToCart: (Medicine) -> Unit,
    onToggleWishlist: (String) -> Unit,
    onOpenOffers: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenPrescriptions: () -> Unit
) {
    val wishlist = userProfile?.wishlistIds ?: emptyList()
    val deliveryLocation = userProfile?.defaultAddress?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.store_address)

    val medicines = (medicinesState as? UiState.Success)?.data ?: emptyList()
    val offers = ((offersState as? UiState.Success)?.data ?: emptyList()).filter { it.active }
    val banners = ((bannersState as? UiState.Success)?.data ?: emptyList()).filter { it.active }

    val popularMeds = medicines.filter { it.popular }.ifEmpty { medicines.take(6) }
    val bestSellers = medicines.filter { it.bestSeller }.ifEmpty { medicines.take(6) }
    val recentMeds = medicines.filter { it.recentlyAdded }.ifEmpty { medicines.takeLast(6) }
    val featuredMeds = medicines.filter { it.featured }.ifEmpty { medicines.take(6) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // 1. Brand Header + Location + Search
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.92f)
                            )
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier.testTag("open_drawer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                contentDescription = "Menu",
                                tint = Color.White
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_pharmacy_logo),
                                contentDescription = "Manas Vihar Pharmacy logo",
                                contentScale = ContentScale.Crop
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.brand_name_upper),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { onOpenProfile() }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = "Delivery location",
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = deliveryLocation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.9f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (notificationCount > 0) {
                                        Badge { Text(notificationCount.coerceAtMost(99).toString()) }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = "Notifications",
                                    tint = Color.White
                                )
                            }
                        }

                        IconButton(
                            onClick = onOpenCart,
                            modifier = Modifier.testTag("home_cart_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (cartCount > 0) {
                                        Badge { Text(cartCount.coerceAtMost(99).toString()) }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ShoppingCart,
                                    contentDescription = "Cart",
                                    tint = Color.White
                                )
                            }
                        }

                        IconButton(
                            onClick = onOpenProfile,
                            modifier = Modifier.testTag("home_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = "Customer Profile",
                                tint = Color.White
                            )
                        }
                    }

                    // Search Bar
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clickable { onOpenSearch() }
                            .testTag("home_search_bar"),
                        shape = MaterialTheme.shapes.medium,
                        color = Color.White,
                        shadowElevation = 3.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Search medicines",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Search tablets, syrups, brands, compositions...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 2. Promotional Banner Slider
        item {
            Spacer(modifier = Modifier.height(14.dp))
            if (banners.isNotEmpty()) {
                val pagerState = rememberPagerState(pageCount = { banners.size })
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        pageSpacing = 12.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) { page ->
                        val banner = banners[page]
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                                .clickable {
                                    when {
                                        banner.ctaText.contains("Chat", ignoreCase = true) -> onOpenChat()
                                        banner.ctaText.contains("Offer", ignoreCase = true) -> onOpenOffers()
                                        else -> onOpenSearch()
                                    }
                                },
                            shape = MaterialTheme.shapes.large,
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                PharmacyImage(
                                    imageData = banner.imageData,
                                    category = "Healthcare Products",
                                    contentDescription = banner.title,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    Color(0xE6053D26),
                                                    Color(0x99085233),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Surface(
                                        color = Color.White.copy(alpha = 0.22f),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = banner.badgeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = banner.title,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = banner.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.92f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        color = Color.White,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = banner.ctaText,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(banners.size) { index ->
                            val selected = pagerState.currentPage == index
                            Box(
                                modifier = Modifier
                                    .size(width = if (selected) 20.dp else 7.dp, height = 7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline
                                    )
                            )
                        }
                    }
                }
            }
        }

        // 3. Quick Shortcuts: Upload Prescription + Customer Support
        item {
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ShortcutActionCard(
                    icon = Icons.Filled.UploadFile,
                    title = "Upload Rx",
                    subtitle = "Pharmacist verify",
                    onClick = onOpenPrescriptions,
                    modifier = Modifier.weight(1f).testTag("home_upload_rx_card")
                )
                ShortcutActionCard(
                    icon = Icons.Filled.HeadsetMic,
                    title = "Support Chat",
                    subtitle = "Live & WhatsApp",
                    onClick = onOpenChat,
                    modifier = Modifier.weight(1f).testTag("home_support_card")
                )
            }
        }

        // 4. Shop by Categories (12 Categories)
        item {
            SectionHeader(
                title = "Shop by Categories",
                actionLabel = "All 12",
                onAction = onOpenSearch
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(PHARMACY_CATEGORIES) { category ->
                    Card(
                        modifier = Modifier
                            .width(96.dp)
                            .clickable { onSelectCategory(category) },
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = categoryIcon(category),
                                    contentDescription = category,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Text(
                                text = category,
                                style = MaterialTheme.typography.labelMedium,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                minLines = 2
                            )
                        }
                    }
                }
            }
        }

        // Loading / Empty handling for catalog
        if (medicinesState is UiState.Loading) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (medicines.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Search,
                    title = "Pharmacy Catalog Ready for Activation",
                    subtitle = "Once the pharmacy administrator initializes the catalog, all medicines and wellness items appear here in real time.",
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            // 5. Special Offers
            if (offers.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Special Offers",
                        actionLabel = "See All",
                        onAction = onOpenOffers
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(offers.take(5), key = { it.id }) { offer ->
                            Card(
                                modifier = Modifier
                                    .width(250.dp)
                                    .clickable { onOpenOffers() },
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StatusPill(
                                        label = offer.discountLabel,
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = Color.White
                                    )
                                    Text(
                                        text = offer.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = offer.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!offer.couponCode.isNullOrBlank()) {
                                        Text(
                                            text = "CODE: ${offer.couponCode}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Popular Medicines
            item {
                MedicineHorizontalShelf(
                    title = "Popular Medicines",
                    medicines = popularMeds,
                    wishlistIds = wishlist,
                    onSeeAll = onOpenSearch,
                    onOpenDetail = onOpenMedicineDetail,
                    onAddToCart = onAddToCart,
                    onToggleWishlist = onToggleWishlist
                )
            }

            // 7. Best Selling Products
            item {
                MedicineHorizontalShelf(
                    title = "Best Selling Products",
                    medicines = bestSellers,
                    wishlistIds = wishlist,
                    onSeeAll = onOpenSearch,
                    onOpenDetail = onOpenMedicineDetail,
                    onAddToCart = onAddToCart,
                    onToggleWishlist = onToggleWishlist
                )
            }

            // 8. Recently Added Medicines
            item {
                MedicineHorizontalShelf(
                    title = "Recently Added Medicines",
                    medicines = recentMeds,
                    wishlistIds = wishlist,
                    onSeeAll = onOpenSearch,
                    onOpenDetail = onOpenMedicineDetail,
                    onAddToCart = onAddToCart,
                    onToggleWishlist = onToggleWishlist
                )
            }

            // 9. Featured Healthcare Products
            item {
                MedicineHorizontalShelf(
                    title = "Featured Healthcare Products",
                    medicines = featuredMeds,
                    wishlistIds = wishlist,
                    onSeeAll = onOpenSearch,
                    onOpenDetail = onOpenMedicineDetail,
                    onAddToCart = onAddToCart,
                    onToggleWishlist = onToggleWishlist
                )
            }
        }
    }
}

@Composable
private fun ShortcutActionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable { onClick() },
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 18.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        TextButton(onClick = onAction) {
            Text(actionLabel)
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun MedicineHorizontalShelf(
    title: String,
    medicines: List<Medicine>,
    wishlistIds: List<String>,
    onSeeAll: () -> Unit,
    onOpenDetail: (String) -> Unit,
    onAddToCart: (Medicine) -> Unit,
    onToggleWishlist: (String) -> Unit
) {
    Column {
        SectionHeader(title = title, actionLabel = "View All", onAction = onSeeAll)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(medicines, key = { it.id }) { med ->
                MedicineProductCard(
                    medicine = med,
                    isWishlisted = med.id in wishlistIds,
                    onToggleWishlist = { onToggleWishlist(med.id) },
                    onAddToCart = { onAddToCart(med) },
                    onViewDetails = { onOpenDetail(med.id) },
                    modifier = Modifier.width(228.dp)
                )
            }
        }
    }
}
