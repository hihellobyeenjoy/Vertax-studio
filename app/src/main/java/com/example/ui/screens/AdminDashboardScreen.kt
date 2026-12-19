package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AdminOrderNote
import com.example.data.OrderMessage
import com.example.data.OrderStatus
import com.example.data.ServiceOrder
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassCard
import com.example.ui.components.MetricTile
import com.example.ui.components.OrderTimelineView
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatTimestamp
import com.example.ui.components.statusColor
import com.example.ui.theme.LocalVortexAccents
import com.example.ui.theme.StatusCompleted
import com.example.ui.theme.StatusConfirmed
import com.example.ui.theme.StatusInProgress
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusRejected
import kotlinx.coroutines.flow.Flow

@Composable
fun AdminDashboardScreen(
    orders: List<ServiceOrder>,
    users: List<UserProfile>,
    servicesCount: Int,
    onSwitchToCustomer: () -> Unit,
    onBootstrapCatalog: () -> Unit,
    onExportCsv: () -> String,
    onOpenOrder: (ServiceOrder) -> Unit,
) {
    val context = LocalContext.current
    val accents = LocalVortexAccents.current
    var search by remember { mutableStateOf("") }
    var filterStatus by remember { mutableStateOf<OrderStatus?>(null) }

    val pending = orders.count { it.parsedStatus == OrderStatus.PENDING }
    val confirmed = orders.count { it.parsedStatus == OrderStatus.CONFIRMED }
    val inProgress = orders.count { it.parsedStatus == OrderStatus.IN_PROGRESS }
    val completed = orders.count { it.parsedStatus == OrderStatus.COMPLETED }
    val rejected = orders.count { it.parsedStatus == OrderStatus.REJECTED }

    val filteredOrders = remember(orders, search, filterStatus) {
        orders.filter { o ->
            val matchStatus = filterStatus == null || o.parsedStatus == filterStatus
            val q = search.trim()
            val matchQ = q.isEmpty() ||
                o.orderCode.contains(q, ignoreCase = true) ||
                o.title.contains(q, ignoreCase = true) ||
                o.customerName.contains(q, ignoreCase = true) ||
                o.serviceName.contains(q, ignoreCase = true)
            matchStatus && matchQ
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Admin Console", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "Role-verified • Live Firestore sync",
                        style = MaterialTheme.typography.bodySmall,
                        color = accents.secondary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .height(48.dp)
                        .clickable(onClick = onSwitchToCustomer)
                        .testTag("switch_customer_view_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Storefront, contentDescription = "Customer view", modifier = Modifier.size(18.dp))
                        Text("Customer", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile("Users", "${users.size}", accents.secondary, Icons.Outlined.Group, Modifier.weight(1f))
                    MetricTile("Total Orders", "${orders.size}", accents.primary, Icons.Outlined.ReceiptLong, Modifier.weight(1f))
                    MetricTile("Pending", "$pending", StatusPending, Icons.Rounded.HourglassTop, Modifier.weight(1f)) {
                        filterStatus = OrderStatus.PENDING
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile("Confirmed", "$confirmed", StatusConfirmed, Icons.Rounded.CheckCircle, Modifier.weight(1f)) {
                        filterStatus = OrderStatus.CONFIRMED
                    }
                    MetricTile("In Progress", "$inProgress", StatusInProgress, Icons.Rounded.PlayArrow, Modifier.weight(1f)) {
                        filterStatus = OrderStatus.IN_PROGRESS
                    }
                    MetricTile("Completed", "$completed", StatusCompleted, Icons.Rounded.Verified, Modifier.weight(1f)) {
                        filterStatus = OrderStatus.COMPLETED
                    }
                }
            }
        }

        // Analytics Bar Chart (Compose Canvas)
        item {
            val chartBars = listOf(
                Triple("Pend", pending, StatusPending),
                Triple("Conf", confirmed, StatusConfirmed),
                Triple("Prog", inProgress, StatusInProgress),
                Triple("Done", completed, StatusCompleted),
                Triple("Rej", rejected, StatusRejected),
            )
            val maxVal = chartBars.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Order Status Breakdown", style = MaterialTheme.typography.titleMedium)
                        Text("${servicesCount} services live", style = MaterialTheme.typography.labelSmall, color = accents.secondary)
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    ) {
                        val barCount = chartBars.size
                        val gap = 24f
                        val barWidth = (size.width - gap * (barCount - 1)) / barCount
                        chartBars.forEachIndexed { idx, (_, value, color) ->
                            val frac = value.toFloat() / maxVal.toFloat()
                            val barHeight = (size.height * frac).coerceAtLeast(if (value > 0) 14f else 6f)
                            val x = idx * (barWidth + gap)
                            val y = size.height - barHeight
                            drawRoundRect(
                                color = color.copy(alpha = 0.16f),
                                topLeft = Offset(x, 0f),
                                size = Size(barWidth, size.height),
                                cornerRadius = CornerRadius(14f, 14f)
                            )
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(x, y),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(14f, 14f)
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        chartBars.forEach { (label, count, color) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$count", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = color)
                                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Quick Actions Row
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val csv = onExportCsv()
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/csv"
                            putExtra(Intent.EXTRA_SUBJECT, "Vortex Studio Orders Report")
                            putExtra(Intent.EXTRA_TEXT, csv)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(sendIntent, "Export Orders CSV"))
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export CSV")
                }
                OutlinedButton(
                    onClick = onBootstrapCatalog,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Seed Catalog")
                }
            }
        }

        // Orders search & filter
        item {
            Text("All Customer Orders", style = MaterialTheme.typography.titleLarge)
        }
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search order ID, customer, or service...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filterStatus == null,
                        onClick = { filterStatus = null },
                        label = { Text("All (${orders.size})") }
                    )
                }
                items(OrderStatus.entries) { status ->
                    val count = orders.count { it.parsedStatus == status }
                    FilterChip(
                        selected = filterStatus == status,
                        onClick = { filterStatus = status },
                        label = { Text("${status.label} ($count)") }
                    )
                }
            }
        }

        if (filteredOrders.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Outlined.Description,
                    title = "No orders in this queue",
                    subtitle = "New customer orders appear here instantaneously via Firestore."
                )
            }
        } else {
            items(filteredOrders, key = { it.id }) { order ->
                OrderSummaryCard(order = order, showCustomerName = true, onClick = { onOpenOrder(order) })
            }
        }
    }
}

@Composable
fun AdminOrderDetailScreen(
    order: ServiceOrder,
    messagesFlow: Flow<List<OrderMessage>>,
    adminNoteFlow: Flow<AdminOrderNote?>,
    onBack: () -> Unit,
    onUpdateStatus: (OrderStatus, String, String, String) -> Unit,
    onSaveInternalNote: (String) -> Unit,
    onSendMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val accents = LocalVortexAccents.current
    val messages by messagesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val adminNote by adminNoteFlow.collectAsStateWithLifecycle(initialValue = null)

    var showConfirmDialog by remember { mutableStateOf(false) }
    var showRejectDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var etaDraft by remember(order.id) { mutableStateOf(order.expectedDelivery) }
    var messageDraft by remember { mutableStateOf("") }
    var rejectReasonDraft by remember { mutableStateOf("") }
    var customUpdateDraft by remember { mutableStateOf("") }
    var internalNoteDraft by remember(adminNote?.note) { mutableStateOf(adminNote?.note.orEmpty()) }
    var chatDraft by remember { mutableStateOf("") }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("Confirm ${order.orderCode}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = etaDraft,
                        onValueChange = { etaDraft = it },
                        label = { Text("Expected Delivery Date (e.g. Dec 28, 2026)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = messageDraft,
                        onValueChange = { messageDraft = it },
                        label = { Text("Message to Customer (Optional)") },
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = StatusConfirmed),
                    onClick = {
                        showConfirmDialog = false
                        onUpdateStatus(OrderStatus.CONFIRMED, etaDraft, messageDraft, "")
                    }
                ) { Text("Confirm Order") }
            },
            dismissButton = { TextButton(onClick = { showConfirmDialog = false }) { Text("Cancel") } }
        )
    }

    if (showRejectDialog) {
        AlertDialog(
            onDismissRequest = { showRejectDialog = false },
            title = { Text("Reject ${order.orderCode}") },
            text = {
                OutlinedTextField(
                    value = rejectReasonDraft,
                    onValueChange = { rejectReasonDraft = it },
                    label = { Text("Rejection Reason (Required) *") },
                    minLines = 3
                )
            },
            confirmButton = {
                Button(
                    enabled = rejectReasonDraft.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRejected),
                    onClick = {
                        showRejectDialog = false
                        onUpdateStatus(OrderStatus.REJECTED, order.expectedDelivery, "", rejectReasonDraft)
                    }
                ) { Text("Reject Order") }
            },
            dismissButton = { TextButton(onClick = { showRejectDialog = false }) { Text("Cancel") } }
        )
    }

    if (showUpdateDialog) {
        AlertDialog(
            onDismissRequest = { showUpdateDialog = false },
            title = { Text("Send Status Update") },
            text = {
                OutlinedTextField(
                    value = customUpdateDraft,
                    onValueChange = { customUpdateDraft = it },
                    label = { Text("Customer-facing update message") },
                    minLines = 3
                )
            },
            confirmButton = {
                Button(
                    enabled = customUpdateDraft.trim().isNotEmpty(),
                    onClick = {
                        showUpdateDialog = false
                        onUpdateStatus(order.parsedStatus, etaDraft, customUpdateDraft, "")
                        customUpdateDraft = ""
                    }
                ) { Text("Send Update") }
            },
            dismissButton = { TextButton(onClick = { showUpdateDialog = false }) { Text("Cancel") } }
        )
    }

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
            Column(modifier = Modifier.weight(1f)) {
                Text("Manage ${order.orderCode}", style = MaterialTheme.typography.titleLarge, color = accents.secondary)
                Text("${order.customerName} • ${order.serviceName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            StatusBadge(status = order.parsedStatus)
            Spacer(Modifier.width(8.dp))
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Admin Action Controls
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = accents.primary.copy(alpha = 0.4f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Order Actions", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { showConfirmDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = StatusConfirmed),
                                modifier = Modifier.weight(1f)
                            ) { Text("Confirm") }
                            Button(
                                onClick = { showRejectDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = StatusRejected),
                                modifier = Modifier.weight(1f)
                            ) { Text("Reject") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { onUpdateStatus(OrderStatus.IN_PROGRESS, etaDraft, "Work is now actively in progress.", "") },
                                colors = ButtonDefaults.buttonColors(containerColor = StatusInProgress),
                                modifier = Modifier.weight(1f)
                            ) { Text("Start Work") }
                            Button(
                                onClick = { onUpdateStatus(OrderStatus.COMPLETED, etaDraft, "Order completed and delivered!", "") },
                                colors = ButtonDefaults.buttonColors(containerColor = StatusCompleted),
                                modifier = Modifier.weight(1f)
                            ) { Text("Complete") }
                        }
                        OutlinedButton(onClick = { showUpdateDialog = true }, modifier = Modifier.fillMaxWidth()) {
                            Text("Send Custom Update Message")
                        }
                    }
                }
            }

            // Customer Info & Requirements
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(order.title, style = MaterialTheme.typography.titleLarge)
                        Text("Customer UID: ${order.userId.take(16)}…", style = MaterialTheme.typography.labelSmall, color = accents.secondary)
                        if (order.customerPhone.isNotBlank()) Text("Phone: ${order.customerPhone}", style = MaterialTheme.typography.bodySmall)
                        if (order.customerEmail.isNotBlank()) Text("Email: ${order.customerEmail}", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(4.dp))
                        Text("Requirements", style = MaterialTheme.typography.titleSmall)
                        Text(order.requirements, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (order.instructions.isNotBlank()) {
                            Text("Instructions: ${order.instructions}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (order.attachments.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text("Attached Files (${order.attachments.size})", style = MaterialTheme.typography.titleSmall)
                            order.attachments.forEach { entry ->
                                val parts = entry.split("|")
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp), tint = accents.secondary)
                                    Text("${parts.getOrNull(0) ?: "File"} • ${parts.getOrNull(2).orEmpty()}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        Text("Submitted ${formatTimestamp(order.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Internal Private Admin Notes
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = StatusPending.copy(alpha = 0.4f)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = StatusPending, modifier = Modifier.size(18.dp))
                            Text("Private Admin Notes (Hidden from customer)", style = MaterialTheme.typography.titleSmall)
                        }
                        OutlinedTextField(
                            value = internalNoteDraft,
                            onValueChange = { internalNoteDraft = it },
                            placeholder = { Text("Add private pricing, developer assignment, or audit notes...") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(onClick = { onSaveInternalNote(internalNoteDraft) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Save Private Note")
                        }
                    }
                }
            }

            // Timeline
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Order Timeline", style = MaterialTheme.typography.titleMedium)
                        OrderTimelineView(status = order.parsedStatus, rejectionReason = order.rejectionReason)
                    }
                }
            }

            // Admin Chat Thread
            item { Text("Customer Thread (${messages.size})", style = MaterialTheme.typography.titleMedium) }
            if (messages.isEmpty()) {
                item {
                    Text("No messages in this thread yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    ChatBubble(message = msg, isMine = msg.senderRole == "ADMIN")
                }
            }
        }

        Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = chatDraft,
                    onValueChange = { chatDraft = it },
                    placeholder = { Text("Reply as Admin Team...") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val txt = chatDraft.trim()
                        if (txt.isNotEmpty()) {
                            onSendMessage(txt)
                            chatDraft = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(accents.heroBrush)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send reply", tint = Color.White)
                }
            }
        }
    }
}
