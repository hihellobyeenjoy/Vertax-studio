package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.OrderStatus
import com.example.data.PromoBanner
import com.example.data.ServiceItem
import com.example.data.ServiceOrder
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassCard
import com.example.ui.components.VortexBrandMark
import com.example.ui.components.bannerDrawableRes
import com.example.ui.components.parseHexColor
import com.example.ui.components.serviceIcon
import com.example.ui.theme.LocalVortexAccents
import com.example.ui.theme.StatusCompleted
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusRejected
import kotlinx.coroutines.delay

@Composable
fun CustomerHomeScreen(
    config: AppConfig,
    profile: UserProfile?,
    services: List<ServiceItem>,
    banners: List<PromoBanner>,
    orders: List<ServiceOrder>,
    unreadNotifCount: Int,
    isAdmin: Boolean,
    showServicesCatalogOnly: Boolean = false,
    onOpenAdmin: () -> Unit,
    onServiceClick: (ServiceItem) -> Unit,
    onQuickPlaceOrder: () -> Unit,
    onOpenOrdersFilter: (OrderStatus?) -> Unit,
    onOpenSupport: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    val context = LocalContext.current
    val accents = LocalVortexAccents.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    val activeServices = remember(services) { services.filter { it.active } }
    val activeBanners = remember(banners) { banners.filter { it.active } }
    val categories = remember(activeServices) {
        listOf("All") + activeServices.map { it.category }.distinct()
    }
    val filteredServices by remember(activeServices, searchQuery, selectedCategory) {
        derivedStateOf {
            activeServices.filter { svc ->
                val matchesCat = selectedCategory == "All" || svc.category == selectedCategory
                val q = searchQuery.trim()
                val matchesQ = q.isEmpty() ||
                    svc.name.contains(q, ignoreCase = true) ||
                    svc.category.contains(q, ignoreCase = true) ||
                    svc.description.contains(q, ignoreCase = true)
                matchesCat && matchesQ
            }
        }
    }

    val pendingCount = remember(orders) { orders.count { it.parsedStatus == OrderStatus.PENDING } }
    val completedCount = remember(orders) { orders.count { it.parsedStatus == OrderStatus.COMPLETED } }
    val firstName = profile?.displayName?.trim()?.substringBefore(" ")?.ifBlank { "Creator" } ?: "Creator"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    VortexBrandMark(size = 40.dp)
                    Column {
                        Text(
                            text = if (showServicesCatalogOnly) "Services Catalog" else config.appName.ifBlank { "Vortex Studio" },
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (showServicesCatalogOnly) "${activeServices.size} live digital solutions" else "Welcome back, $firstName",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isAdmin) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accents.primary.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, accents.primary.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .clickable(onClick = onOpenAdmin)
                                .testTag("open_admin_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AdminPanelSettings,
                                    contentDescription = "Admin console",
                                    tint = accents.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    "Admin",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = accents.secondary
                                )
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                    }
                    IconButton(onClick = onOpenNotifications, modifier = Modifier.testTag("header_notifications_btn")) {
                        Box {
                            Icon(Icons.Outlined.Notifications, contentDescription = "Notifications")
                            if (unreadNotifCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 4.dp, y = (-3).dp)
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(StatusRejected)
                                )
                            }
                        }
                    }
                    IconButton(onClick = onOpenProfile, modifier = Modifier.testTag("header_profile_btn")) {
                        Icon(Icons.Outlined.Person, contentDescription = "Profile")
                    }
                }
            }
        }

        // Dynamic announcement strip
        if (!showServicesCatalogOnly && config.announcementEnabled && config.announcement.isNotBlank()) {
            item {
                GlassCard(
                    cornerRadius = 16.dp,
                    backgroundColor = accents.primary.copy(alpha = 0.12f),
                    borderColor = accents.primary.copy(alpha = 0.4f),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = accents.secondary, modifier = Modifier.size(20.dp))
                        Text(
                            config.announcement,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Auto-sliding promotional banner carousel
        if (!showServicesCatalogOnly && activeBanners.isNotEmpty()) {
            item {
                val pagerState = rememberPagerState(pageCount = { activeBanners.size })
                LaunchedEffect(activeBanners.size) {
                    if (activeBanners.size > 1) {
                        while (true) {
                            delay(4500L)
                            val next = (pagerState.currentPage + 1) % activeBanners.size
                            pagerState.animateScrollToPage(next)
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalPager(
                        state = pagerState,
                        pageSpacing = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(168.dp)
                    ) { page ->
                        val banner = activeBanners[page]
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(22.dp))
                                .border(
                                    1.dp,
                                    Brush.linearGradient(
                                        listOf(accents.primary.copy(alpha = 0.55f), accents.secondary.copy(alpha = 0.35f))
                                    ),
                                    RoundedCornerShape(22.dp)
                                )
                                .clickable {
                                    if (banner.actionUrl.startsWith("http")) {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(banner.actionUrl)))
                                        }
                                    } else {
                                        onQuickPlaceOrder()
                                    }
                                }
                        ) {
                            Image(
                                painter = painterResource(id = bannerDrawableRes(banner.imageKey)),
                                contentDescription = banner.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color(0xE807090F),
                                                Color(0xB807090F),
                                                Color(0x2807090F),
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (banner.badge.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = accents.secondary.copy(alpha = 0.22f),
                                        border = BorderStroke(1.dp, accents.secondary.copy(alpha = 0.6f))
                                    ) {
                                        Text(
                                            banner.badge.uppercase(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = accents.secondary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                        )
                                    }
                                } else Spacer(Modifier.height(4.dp))
                                Column(
                                    modifier = Modifier.fillMaxWidth(0.76f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        banner.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        banner.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFD2DAEC),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    if (activeBanners.size > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(activeBanners.size) { index ->
                                val active = pagerState.currentPage == index
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .height(6.dp)
                                        .width(if (active) 22.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) accents.secondary
                                            else MaterialTheme.colorScheme.outline
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compact floating quick access strip
        if (!showServicesCatalogOnly) {
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        QuickAccessChip("New Order", Icons.Rounded.AddCircle, accents.primary) {
                            onQuickPlaceOrder()
                        }
                    }
                    item {
                        QuickAccessChip("My Orders (${orders.size})", Icons.Outlined.ReceiptLong, accents.secondary) {
                            onOpenOrdersFilter(null)
                        }
                    }
                    item {
                        QuickAccessChip("Pending ($pendingCount)", Icons.Rounded.HourglassTop, StatusPending) {
                            onOpenOrdersFilter(OrderStatus.PENDING)
                        }
                    }
                    item {
                        QuickAccessChip("Done ($completedCount)", Icons.Rounded.Verified, StatusCompleted) {
                            onOpenOrdersFilter(OrderStatus.COMPLETED)
                        }
                    }
                    item {
                        QuickAccessChip("Support", Icons.Outlined.SupportAgent, Color(0xFFA78BFA)) {
                            onOpenSupport()
                        }
                    }
                }
            }
        }

        // Search bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search services or categories...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedBorderColor = accents.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("services_search_input")
            )
        }

        // Category filter chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { category ->
                    val selected = category == selectedCategory
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = category },
                        label = {
                            Text(
                                category,
                                maxLines = 1,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accents.primary.copy(alpha = 0.22f),
                            selectedLabelColor = accents.secondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            selectedBorderColor = accents.primary
                        )
                    )
                }
            }
        }

        // Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (selectedCategory == "All") "Digital Services" else selectedCategory,
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    "${filteredServices.size} available",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (filteredServices.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Outlined.Search,
                    title = "No matching services",
                    subtitle = "Try clearing your search term or switching categories."
                )
            }
        } else {
            items(filteredServices, key = { it.id }) { service ->
                ServiceCard(service = service, onClick = { onServiceClick(service) })
            }
        }

        // Optional AdMob placeholder slot only when enabled by Admin with a real Ad Unit ID
        if (config.admobEnabled && config.admobBannerId.isNotBlank()) {
            item {
                GlassCard(
                    cornerRadius = 14.dp,
                    backgroundColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Ad Integration Active",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            config.admobBannerId.take(24),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAccessChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier
            .height(48.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            Text(
                label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ServiceCard(service: ServiceItem, onClick: () -> Unit) {
    val accents = LocalVortexAccents.current
    val accent = parseHexColor(service.accentHex, accents.primary)
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("service_card_${service.id}"),
        cornerRadius = 20.dp,
        borderColor = accent.copy(alpha = 0.3f),
        onClick = onClick,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(accent.copy(alpha = 0.25f), accent.copy(alpha = 0.08f))
                        )
                    )
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = serviceIcon(service.iconKey),
                    contentDescription = service.name,
                    tint = accent,
                    modifier = Modifier.size(26.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        service.category.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (service.featured) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accents.secondary.copy(alpha = 0.14f)
                        ) {
                            Text(
                                "POPULAR",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = accents.secondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    service.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    service.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (service.priceLabel.isNotBlank()) {
                        Text(
                            service.priceLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (service.deliveryTime.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Outlined.AccessTime,
                                contentDescription = "Estimated delivery",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                service.deliveryTime,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
