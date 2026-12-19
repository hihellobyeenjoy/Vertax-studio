package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.AppNotification
import com.example.data.OrderStatus
import com.example.data.PromoBanner
import com.example.data.ServiceItem
import com.example.data.ServiceOrder
import com.example.data.UserProfile
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.formatShortDate
import com.example.ui.components.formatTimestamp
import com.example.ui.components.parseHexColor
import com.example.ui.components.serviceIcon
import com.example.ui.theme.LocalVortexAccents
import com.example.ui.theme.StatusCompleted
import com.example.ui.theme.StatusRejected

@Composable
fun AdminCatalogScreen(
    services: List<ServiceItem>,
    banners: List<PromoBanner>,
    onUpsertService: (ServiceItem) -> Unit,
    onToggleService: (String, Boolean) -> Unit,
    onDeleteService: (String) -> Unit,
    onUpsertBanner: (PromoBanner) -> Unit,
    onToggleBanner: (String, Boolean) -> Unit,
    onDeleteBanner: (String) -> Unit,
) {
    val accents = LocalVortexAccents.current
    var showBannersTab by remember { mutableStateOf(false) }
    var editingService by remember { mutableStateOf<ServiceItem?>(null) }
    var editingBanner by remember { mutableStateOf<PromoBanner?>(null) }

    editingService?.let { draft ->
        ServiceEditorDialog(
            initial = draft,
            onDismiss = { editingService = null },
            onSave = {
                onUpsertService(it)
                editingService = null
            }
        )
    }

    editingBanner?.let { draft ->
        BannerEditorDialog(
            initial = draft,
            onDismiss = { editingBanner = null },
            onSave = {
                onUpsertBanner(it)
                editingBanner = null
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Catalog & Banners", style = MaterialTheme.typography.headlineLarge)
                Button(
                    onClick = {
                        if (showBannersTab) editingBanner = PromoBanner(sortOrder = (banners.size + 1).toLong())
                        else editingService = ServiceItem(sortOrder = (services.size + 1).toLong())
                    }
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (showBannersTab) "Banner" else "Service")
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = !showBannersTab,
                    onClick = { showBannersTab = false },
                    label = { Text("Services (${services.size})") }
                )
                FilterChip(
                    selected = showBannersTab,
                    onClick = { showBannersTab = true },
                    label = { Text("Banners (${banners.size})") }
                )
            }
        }

        if (!showBannersTab) {
            items(services, key = { it.id }) { svc ->
                val accent = parseHexColor(svc.accentHex, accents.primary)
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(serviceIcon(svc.iconKey), contentDescription = svc.name, tint = accent)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(svc.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${svc.category} • ${svc.priceLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = svc.active, onCheckedChange = { onToggleService(svc.id, it) })
                        IconButton(onClick = { editingService = svc }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit service")
                        }
                        IconButton(onClick = { onDeleteService(svc.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete service", tint = StatusRejected)
                        }
                    }
                }
            }
        } else {
            items(banners, key = { it.id }) { banner ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.Campaign, contentDescription = null, tint = accents.secondary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(banner.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(banner.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                        }
                        Switch(checked = banner.active, onCheckedChange = { onToggleBanner(banner.id, it) })
                        IconButton(onClick = { editingBanner = banner }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit banner")
                        }
                        IconButton(onClick = { onDeleteBanner(banner.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete banner", tint = StatusRejected)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceEditorDialog(
    initial: ServiceItem,
    onDismiss: () -> Unit,
    onSave: (ServiceItem) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var category by remember { mutableStateOf(initial.category.ifBlank { "Bots & Automation" }) }
    var description by remember { mutableStateOf(initial.description) }
    var priceLabel by remember { mutableStateOf(initial.priceLabel) }
    var deliveryTime by remember { mutableStateOf(initial.deliveryTime) }
    var iconKey by remember { mutableStateOf(initial.iconKey.ifBlank { "code" }) }
    var accentHex by remember { mutableStateOf(initial.accentHex.ifBlank { "#8B5CF6" }) }
    var featuresRaw by remember { mutableStateOf(initial.features.joinToString("\n")) }
    var reqsRaw by remember { mutableStateOf(initial.requirements.joinToString("\n")) }
    var featured by remember { mutableStateOf(initial.featured) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "New Service" else "Edit Service") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(380.dp)) {
                item { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Service Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category *") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description *") }, minLines = 3, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = priceLabel, onValueChange = { priceLabel = it }, label = { Text("Pricing Label") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = deliveryTime, onValueChange = { deliveryTime = it }, label = { Text("Est. Delivery") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = iconKey, onValueChange = { iconKey = it }, label = { Text("Icon Key (telegram/android/ai/web)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = accentHex, onValueChange = { accentHex = it }, label = { Text("Accent Hex (#8B5CF6)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = featuresRaw, onValueChange = { featuresRaw = it }, label = { Text("Features (1 per line)") }, minLines = 2, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = reqsRaw, onValueChange = { reqsRaw = it }, label = { Text("Requirements (1 per line)") }, minLines = 2, modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Mark as Featured")
                        Switch(checked = featured, onCheckedChange = { featured = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.trim().length >= 2 && description.trim().length >= 4,
                onClick = {
                    onSave(
                        initial.copy(
                            name = name,
                            category = category,
                            description = description,
                            priceLabel = priceLabel,
                            deliveryTime = deliveryTime,
                            iconKey = iconKey,
                            accentHex = accentHex,
                            features = featuresRaw.lines().map { it.trim() }.filter { it.isNotEmpty() },
                            requirements = reqsRaw.lines().map { it.trim() }.filter { it.isNotEmpty() },
                            featured = featured
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun BannerEditorDialog(
    initial: PromoBanner,
    onDismiss: () -> Unit,
    onSave: (PromoBanner) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var subtitle by remember { mutableStateOf(initial.subtitle) }
    var badge by remember { mutableStateOf(initial.badge) }
    var imageKey by remember { mutableStateOf(initial.imageKey.ifBlank { "bots" }) }
    var actionUrl by remember { mutableStateOf(initial.actionUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "New Banner" else "Edit Banner") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true)
                OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Subtitle *") }, minLines = 2)
                OutlinedTextField(value = badge, onValueChange = { badge = it }, label = { Text("Badge (e.g. FEATURED)") }, singleLine = true)
                OutlinedTextField(value = imageKey, onValueChange = { imageKey = it }, label = { Text("Artwork Key (bots / apps / ai)") }, singleLine = true)
                OutlinedTextField(value = actionUrl, onValueChange = { actionUrl = it }, label = { Text("Optional Click URL") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                enabled = title.trim().length >= 2 && subtitle.trim().length >= 2,
                onClick = { onSave(initial.copy(title = title, subtitle = subtitle, badge = badge, imageKey = imageKey, actionUrl = actionUrl)) }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AdminUsersScreen(
    users: List<UserProfile>,
    orders: List<ServiceOrder>,
    onToggleAccountDisabled: (String, Boolean) -> Unit,
    onSendDirectNotification: (String, String, String) -> Unit
) {
    val accents = LocalVortexAccents.current
    var search by remember { mutableStateOf("") }
    var notifyUser by remember { mutableStateOf<UserProfile?>(null) }
    var notifyTitle by remember { mutableStateOf("") }
    var notifyBody by remember { mutableStateOf("") }

    notifyUser?.let { target ->
        AlertDialog(
            onDismissRequest = { notifyUser = null },
            title = { Text("Message ${target.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = notifyTitle, onValueChange = { notifyTitle = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = notifyBody, onValueChange = { notifyBody = it }, label = { Text("Message") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(
                    enabled = notifyTitle.isNotBlank() && notifyBody.isNotBlank(),
                    onClick = {
                        onSendDirectNotification(target.userId.ifBlank { target.id }, notifyTitle, notifyBody)
                        notifyUser = null
                        notifyTitle = ""
                        notifyBody = ""
                    }
                ) { Text("Send") }
            },
            dismissButton = { TextButton(onClick = { notifyUser = null }) { Text("Cancel") } }
        )
    }

    val filtered = remember(users, search) {
        val q = search.trim()
        if (q.isEmpty()) users else users.filter {
            it.customerCode.contains(q, true) ||
                it.displayName.contains(q, true) ||
                it.phoneNumber.contains(q, true) ||
                it.email.contains(q, true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("Customers (${users.size})", style = MaterialTheme.typography.headlineLarge)
                Text("Search by User ID, phone, or email", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("VTX-..., phone, or name...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
        items(filtered, key = { it.id }) { u ->
            val uid = u.userId.ifBlank { u.id }
            val userOrderCount = orders.count { it.userId == uid }
            val isDisabled = u.accountStatus == "DISABLED"
            GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = if (isDisabled) StatusRejected.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(u.displayName.ifBlank { "Customer" }, style = MaterialTheme.typography.titleMedium)
                            Text(u.customerCode, style = MaterialTheme.typography.labelSmall, color = accents.secondary)
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = (if (isDisabled) StatusRejected else StatusCompleted).copy(alpha = 0.14f)
                        ) {
                            Text(
                                u.accountStatus,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isDisabled) StatusRejected else StatusCompleted,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (u.email.isNotBlank()) Text(u.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (u.phoneNumber.isNotBlank()) Text("${u.countryCode} ${u.phoneNumber}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$userOrderCount order(s) • Joined ${formatShortDate(u.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { notifyUser = u }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Notify")
                        }
                        OutlinedButton(
                            onClick = { onToggleAccountDisabled(uid, !isDisabled) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = if (isDisabled) StatusCompleted else StatusRejected),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(if (isDisabled) Icons.Rounded.CheckCircle else Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isDisabled) "Restore" else "Disable")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminBroadcastAndSettingsScreen(
    config: AppConfig,
    orders: List<ServiceOrder>,
    notifications: List<AppNotification>,
    onSendNotification: (recipients: List<String>, title: String, body: String) -> Unit,
    onSaveConfig: (AppConfig) -> Unit
) {
    val accents = LocalVortexAccents.current
    var showSettings by remember { mutableStateOf(true) }

    // Broadcast form state
    var targetMode by remember { mutableStateOf("ALL") } // ALL, PENDING, IN_PROGRESS
    var bTitle by remember { mutableStateOf("") }
    var bBody by remember { mutableStateOf("") }
    var confirmAllDialog by remember { mutableStateOf(false) }

    // Settings form state
    var appName by remember(config.appName) { mutableStateOf(config.appName) }
    var tagline by remember(config.tagline) { mutableStateOf(config.tagline) }
    var accentPreset by remember(config.accentPreset) { mutableStateOf(config.accentPreset) }
    var announcement by remember(config.announcement) { mutableStateOf(config.announcement) }
    var announcementEnabled by remember(config.announcementEnabled) { mutableStateOf(config.announcementEnabled) }
    var maintenanceMode by remember(config.maintenanceMode) { mutableStateOf(config.maintenanceMode) }
    var maintenanceMessage by remember(config.maintenanceMessage) { mutableStateOf(config.maintenanceMessage) }
    var forceUpdate by remember(config.forceUpdate) { mutableStateOf(config.forceUpdate) }
    var latestVersion by remember(config.latestAppVersion) { mutableStateOf(config.latestAppVersion) }
    var whatsapp by remember(config.whatsapp) { mutableStateOf(config.whatsapp) }
    var whatsappEnabled by remember(config.whatsappEnabled) { mutableStateOf(config.whatsappEnabled) }
    var telegram by remember(config.telegram) { mutableStateOf(config.telegram) }
    var telegramEnabled by remember(config.telegramEnabled) { mutableStateOf(config.telegramEnabled) }
    var email by remember(config.supportEmail) { mutableStateOf(config.supportEmail) }
    var emailEnabled by remember(config.supportEmailEnabled) { mutableStateOf(config.supportEmailEnabled) }
    var phone by remember(config.supportPhone) { mutableStateOf(config.supportPhone) }
    var phoneEnabled by remember(config.supportPhoneEnabled) { mutableStateOf(config.supportPhoneEnabled) }
    var website by remember(config.websiteUrl) { mutableStateOf(config.websiteUrl) }
    var websiteEnabled by remember(config.websiteEnabled) { mutableStateOf(config.websiteEnabled) }
    var admobBannerId by remember(config.admobBannerId) { mutableStateOf(config.admobBannerId) }
    var admobEnabled by remember(config.admobEnabled) { mutableStateOf(config.admobEnabled) }

    if (confirmAllDialog) {
        AlertDialog(
            onDismissRequest = { confirmAllDialog = false },
            title = { Text("Broadcast to All Users?") },
            text = { Text("This alert will appear immediately in every customer's notification center.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmAllDialog = false
                        onSendNotification(listOf("ALL"), bTitle, bBody)
                        bTitle = ""
                        bBody = ""
                    }
                ) { Text("Send Broadcast") }
            },
            dismissButton = { TextButton(onClick = { confirmAllDialog = false }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Alerts & App Settings", style = MaterialTheme.typography.headlineLarge) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(selected = showSettings, onClick = { showSettings = true }, label = { Text("App Settings") })
                FilterChip(selected = !showSettings, onClick = { showSettings = false }, label = { Text("Broadcasts (${notifications.size})") })
            }
        }

        if (showSettings) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Branding & Theme (Live)", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(value = appName, onValueChange = { appName = it }, label = { Text("App Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text("Tagline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Text("Accent Gradient Preset", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("VIOLET_CYAN", "COBALT_MINT", "AMETHYST_GOLD")) { preset ->
                                FilterChip(
                                    selected = accentPreset == preset,
                                    onClick = { accentPreset = preset },
                                    label = { Text(preset.replace("_", " + ")) }
                                )
                            }
                        }
                    }
                }
            }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Announcement & System Flags", style = MaterialTheme.typography.titleMedium)
                        ToggleField("Show Home Announcement", announcementEnabled) { announcementEnabled = it }
                        OutlinedTextField(value = announcement, onValueChange = { announcement = it }, label = { Text("Announcement Text") }, modifier = Modifier.fillMaxWidth())
                        ToggleField("Maintenance Mode", maintenanceMode) { maintenanceMode = it }
                        OutlinedTextField(value = maintenanceMessage, onValueChange = { maintenanceMessage = it }, label = { Text("Maintenance Message") }, modifier = Modifier.fillMaxWidth())
                        ToggleField("Force Update Prompt", forceUpdate) { forceUpdate = it }
                        OutlinedTextField(value = latestVersion, onValueChange = { latestVersion = it }, label = { Text("Latest Version") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Contact Channels", style = MaterialTheme.typography.titleMedium)
                        ToggleField("Enable WhatsApp", whatsappEnabled) { whatsappEnabled = it }
                        OutlinedTextField(value = whatsapp, onValueChange = { whatsapp = it }, label = { Text("WhatsApp Number (+91...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        ToggleField("Enable Telegram", telegramEnabled) { telegramEnabled = it }
                        OutlinedTextField(value = telegram, onValueChange = { telegram = it }, label = { Text("Telegram Handle (@...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        ToggleField("Enable Email", emailEnabled) { emailEnabled = it }
                        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Support Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        ToggleField("Enable Phone", phoneEnabled) { phoneEnabled = it }
                        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Support Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        ToggleField("Enable Website", websiteEnabled) { websiteEnabled = it }
                        OutlinedTextField(value = website, onValueChange = { website = it }, label = { Text("Website URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Advertising (Google AdMob)", style = MaterialTheme.typography.titleMedium)
                        ToggleField("Enable Ad Slot", admobEnabled) { admobEnabled = it }
                        OutlinedTextField(value = admobBannerId, onValueChange = { admobBannerId = it }, label = { Text("AdMob Banner Unit ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            item {
                GradientPrimaryButton(
                    text = "Publish Settings Live",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        onSaveConfig(
                            config.copy(
                                appName = appName,
                                tagline = tagline,
                                accentPreset = accentPreset,
                                announcement = announcement,
                                announcementEnabled = announcementEnabled,
                                maintenanceMode = maintenanceMode,
                                maintenanceMessage = maintenanceMessage,
                                forceUpdate = forceUpdate,
                                latestAppVersion = latestVersion,
                                whatsapp = whatsapp,
                                whatsappEnabled = whatsappEnabled,
                                telegram = telegram,
                                telegramEnabled = telegramEnabled,
                                supportEmail = email,
                                supportEmailEnabled = emailEnabled,
                                supportPhone = phone,
                                supportPhoneEnabled = phoneEnabled,
                                websiteUrl = website,
                                websiteEnabled = websiteEnabled,
                                admobBannerId = admobBannerId,
                                admobEnabled = admobEnabled
                            )
                        )
                    }
                )
            }
        } else {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Send Push / In-App Alert", style = MaterialTheme.typography.titleMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("ALL" to "All Users", "PENDING" to "Pending Orders", "IN_PROGRESS" to "In Progress")) { (key, label) ->
                                FilterChip(selected = targetMode == key, onClick = { targetMode = key }, label = { Text(label) })
                            }
                        }
                        OutlinedTextField(value = bTitle, onValueChange = { bTitle = it }, label = { Text("Notification Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = bBody, onValueChange = { bBody = it }, label = { Text("Message Body *") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                        GradientPrimaryButton(
                            text = "Send Notification",
                            enabled = bTitle.isNotBlank() && bBody.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                if (targetMode == "ALL") {
                                    confirmAllDialog = true
                                } else {
                                    val status = OrderStatus.fromRaw(targetMode)
                                    val uids = orders.filter { it.parsedStatus == status }.map { it.userId }.distinct()
                                    if (uids.isNotEmpty()) {
                                        onSendNotification(uids, bTitle, bBody)
                                        bTitle = ""
                                        bBody = ""
                                    }
                                }
                            }
                        )
                    }
                }
            }
            item { Text("Recent Notification History", style = MaterialTheme.typography.titleMedium) }
            items(notifications.take(25), key = { it.id }) { n ->
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(n.title, style = MaterialTheme.typography.titleSmall)
                            Text(n.recipientId.take(8), style = MaterialTheme.typography.labelSmall, color = accents.secondary)
                        }
                        Text(n.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                        Text(formatTimestamp(n.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleField(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
