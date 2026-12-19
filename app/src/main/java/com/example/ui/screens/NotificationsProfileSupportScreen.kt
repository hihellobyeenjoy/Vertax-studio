package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.AppNotification
import com.example.data.OrderStatus
import com.example.data.ServiceOrder
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.MetricTile
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.LocalVortexAccents
import com.example.ui.theme.StatusCompleted
import com.example.ui.theme.StatusConfirmed
import com.example.ui.theme.StatusInProgress
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusRejected
import com.example.util.SoundEffects

@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    onMarkRead: (String) -> Unit,
    onDelete: (String) -> Unit,
    onOpenOrder: (String) -> Unit
) {
    val accents = LocalVortexAccents.current
    val unread = notifications.count { !it.read }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("Notifications", style = MaterialTheme.typography.headlineLarge)
                Text(
                    if (unread > 0) "$unread unread alert(s) • Live updates" else "All caught up",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (notifications.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Outlined.Notifications,
                    title = "No notifications yet",
                    subtitle = "Order confirmations, status updates, support replies, and announcements will appear here in real time."
                )
            }
        } else {
            items(notifications, key = { it.id }) { notif ->
                val (icon, tint) = when (notif.type) {
                    "ORDER_CONFIRMED" -> Icons.Rounded.CheckCircle to StatusConfirmed
                    "ORDER_COMPLETED" -> Icons.Rounded.Verified to StatusCompleted
                    "ORDER_REJECTED", "CANCEL_REQUEST" -> Icons.Rounded.Cancel to StatusRejected
                    "ORDER_PROGRESS" -> Icons.Rounded.HourglassTop to StatusInProgress
                    "SUPPORT_MESSAGE" -> Icons.Rounded.Forum to accents.secondary
                    "NEW_ORDER" -> Icons.Rounded.NotificationsActive to StatusPending
                    else -> Icons.Outlined.Campaign to accents.primary
                }
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (!notif.read) tint.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                    backgroundColor = if (!notif.read) tint.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceContainer,
                    onClick = {
                        if (!notif.read && notif.recipientId != "ALL") onMarkRead(notif.id)
                        if (notif.orderId.isNotBlank()) onOpenOrder(notif.orderId)
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tint.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = notif.type, tint = tint, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                notif.title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (!notif.read) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                            Text(
                                notif.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                formatTimestamp(notif.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (notif.recipientId != "ALL") {
                            IconButton(onClick = { onDelete(notif.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ContactSupportScreen(
    config: AppConfig,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val accents = LocalVortexAccents.current

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text("Contact & Support", style = MaterialTheme.typography.titleLarge)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = accents.primary.copy(alpha = 0.4f)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accents.primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.SupportAgent, contentDescription = null, tint = accents.secondary, modifier = Modifier.size(26.dp))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(config.appName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                config.supportMessage.ifBlank { "Reach our support desk for quotes, technical help, and order inquiries." },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (config.whatsappEnabled && config.whatsapp.isNotBlank()) {
                item {
                    ContactChannelCard("WhatsApp", config.whatsapp, Icons.Rounded.Forum, Color(0xFF10B981)) {
                        val clean = config.whatsapp.filter { it.isDigit() }
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$clean"))) }
                    }
                }
            }
            if (config.telegramEnabled && config.telegram.isNotBlank()) {
                item {
                    ContactChannelCard("Telegram", config.telegram, Icons.Rounded.NotificationsActive, Color(0xFF38BDF8)) {
                        val handle = config.telegram.removePrefix("@").removePrefix("https://t.me/")
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/$handle"))) }
                    }
                }
            }
            if (config.supportEmailEnabled && config.supportEmail.isNotBlank()) {
                item {
                    ContactChannelCard("Email", config.supportEmail, Icons.Outlined.Email, accents.primary) {
                        runCatching { context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${config.supportEmail}"))) }
                    }
                }
            }
            if (config.supportPhoneEnabled && config.supportPhone.isNotBlank()) {
                item {
                    ContactChannelCard("Phone", config.supportPhone, Icons.Outlined.Phone, StatusPending) {
                        runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${config.supportPhone}"))) }
                    }
                }
            }
            if (config.websiteEnabled && config.websiteUrl.isNotBlank()) {
                item {
                    ContactChannelCard("Website", config.websiteUrl, Icons.Outlined.Language, accents.secondary) {
                        val url = if (config.websiteUrl.startsWith("http")) config.websiteUrl else "https://${config.websiteUrl}"
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                    }
                }
            }

            if (!config.whatsappEnabled && !config.telegramEnabled && !config.supportEmailEnabled && !config.supportPhoneEnabled && !config.websiteEnabled ||
                (config.whatsapp.isBlank() && config.telegram.isBlank() && config.supportEmail.isBlank() && config.supportPhone.isBlank() && config.websiteUrl.isBlank())
            ) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Direct contact channels can be configured live inside Admin → Settings. You can also message the team directly inside any order.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactChannelCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = accent.copy(alpha = 0.35f),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("Open", style = MaterialTheme.typography.labelLarge, color = accent)
        }
    }
}

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    config: AppConfig,
    orders: List<ServiceOrder>,
    darkTheme: Boolean,
    isAdmin: Boolean,
    onOpenAdmin: () -> Unit,
    onOpenSupport: () -> Unit,
    onSaveProfile: (name: String, phone: String, countryCode: String, email: String, sound: Boolean, dark: Boolean) -> Unit,
    onToggleTheme: (Boolean) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val accents = LocalVortexAccents.current
    val pendingCount = orders.count { it.parsedStatus == OrderStatus.PENDING }
    val completedCount = orders.count { it.parsedStatus == OrderStatus.COMPLETED }

    var editing by remember { mutableStateOf(false) }
    var nameDraft by remember(profile?.displayName) { mutableStateOf(profile?.displayName.orEmpty()) }
    var phoneDraft by remember(profile?.phoneNumber) { mutableStateOf(profile?.phoneNumber.orEmpty()) }
    var codeDraft by remember(profile?.countryCode) { mutableStateOf(profile?.countryCode?.ifBlank { "+91" } ?: "+91") }
    var emailDraft by remember(profile?.email) { mutableStateOf(profile?.email.orEmpty()) }
    var infoDialogTitle by remember { mutableStateOf<String?>(null) }
    var infoDialogBody by remember { mutableStateOf("") }
    var copiedId by remember { mutableStateOf(false) }

    val soundEnabled = profile?.soundAlerts ?: true

    if (infoDialogTitle != null) {
        AlertDialog(
            onDismissRequest = { infoDialogTitle = null },
            title = { Text(infoDialogTitle.orEmpty()) },
            text = { Text(infoDialogBody) },
            confirmButton = {
                TextButton(onClick = { infoDialogTitle = null }) { Text("Close") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Profile & Settings", style = MaterialTheme.typography.headlineLarge)
        }

        // Identity Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = accents.primary.copy(alpha = 0.4f)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(accents.heroBrush),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                (profile?.displayName?.take(1)?.uppercase() ?: "U"),
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                profile?.displayName?.ifBlank { "Customer" } ?: "Customer",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                profile?.email?.ifBlank { "No email added" } ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.clickable {
                                    val code = profile?.customerCode.orEmpty()
                                    if (code.isNotEmpty()) {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("User ID", code))
                                        copiedId = true
                                    }
                                }
                            ) {
                                Text(
                                    profile?.customerCode?.ifBlank { "VTX-ACTIVE" } ?: "VTX-ACTIVE",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accents.secondary
                                )
                                Icon(
                                    Icons.Outlined.ContentCopy,
                                    contentDescription = "Copy User ID",
                                    tint = if (copiedId) StatusCompleted else accents.secondary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile("Total", "${orders.size}", accents.primary, Icons.Outlined.Description, Modifier.weight(1f))
                        MetricTile("Pending", "$pendingCount", StatusPending, Icons.Rounded.HourglassTop, Modifier.weight(1f))
                        MetricTile("Done", "$completedCount", StatusCompleted, Icons.Rounded.Verified, Modifier.weight(1f))
                    }
                }
            }
        }

        // Admin entry button (role-verified!)
        if (isAdmin) {
            item {
                GradientPrimaryButton(
                    text = "Open Admin Control Panel",
                    leadingIcon = Icons.Rounded.AdminPanelSettings,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "profile_open_admin_btn",
                    onClick = onOpenAdmin
                )
            }
        }

        // Edit Profile Section
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Account Details", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { editing = !editing }) {
                            Text(if (editing) "Cancel" else "Edit")
                        }
                    }
                    if (editing) {
                        OutlinedTextField(
                            value = nameDraft,
                            onValueChange = { nameDraft = it },
                            label = { Text("Display Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = codeDraft,
                                onValueChange = { codeDraft = it },
                                label = { Text("Code") },
                                singleLine = true,
                                modifier = Modifier.width(88.dp)
                            )
                            OutlinedTextField(
                                value = phoneDraft,
                                onValueChange = { phoneDraft = it },
                                label = { Text("Phone Number") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = emailDraft,
                            onValueChange = { emailDraft = it },
                            label = { Text("Email (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onSaveProfile(nameDraft, phoneDraft, codeDraft, emailDraft, soundEnabled, darkTheme)
                                editing = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Save Profile") }
                    } else {
                        ProfileInfoRow("Phone", if (profile?.phoneNumber.isNullOrBlank()) "Not set (tap Edit)" else "${profile?.countryCode} ${profile?.phoneNumber}")
                        ProfileInfoRow("Status", profile?.accountStatus ?: "ACTIVE")
                        ProfileInfoRow("Joined", formatTimestamp(profile?.createdAt))
                    }
                }
            }
        }

        // Preferences
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Preferences", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.VolumeUp, contentDescription = null, tint = accents.secondary)
                            Column {
                                Text("Sound Effects", style = MaterialTheme.typography.bodyLarge)
                                Text("Distinct tones for order events", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = soundEnabled, onCheckedChange = onToggleSound)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.DarkMode, contentDescription = null, tint = accents.primary)
                            Column {
                                Text("Dark Obsidian Theme", style = MaterialTheme.typography.bodyLarge)
                                Text("Switch between dark & light modes", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = darkTheme, onCheckedChange = onToggleTheme)
                    }
                    OutlinedButton(
                        onClick = { SoundEffects.play("order_completed", true) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Preview Notification Sound") }
                }
            }
        }

        // Legal & Support
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ProfileLinkRow("Help & Contact Support", Icons.Outlined.SupportAgent) { onOpenSupport() }
                    ProfileLinkRow("Privacy Policy", Icons.Outlined.PrivacyTip) {
                        infoDialogTitle = "Privacy Policy"
                        infoDialogBody = config.privacyPolicy
                    }
                    ProfileLinkRow("Terms & Conditions", Icons.Outlined.Description) {
                        infoDialogTitle = "Terms & Conditions"
                        infoDialogBody = config.termsText
                    }
                }
            }
        }

        // Logout
        item {
            OutlinedButton(
                onClick = onLogout,
                border = BorderStroke(1.dp, StatusRejected.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRejected),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("logout_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Log Out")
            }
        }
    }
}

@Composable
private fun ProfileInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
    }
}

@Composable
private fun ProfileLinkRow(label: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    }
}
