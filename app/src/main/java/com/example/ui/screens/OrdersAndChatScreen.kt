package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.OrderMessage
import com.example.data.OrderStatus
import com.example.data.ServiceOrder
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassCard
import com.example.ui.components.OrderTimelineView
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatShortDate
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.LocalVortexAccents
import com.example.ui.theme.StatusCompleted
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusRejected
import kotlinx.coroutines.flow.Flow

@Composable
fun MyOrdersScreen(
    orders: List<ServiceOrder>,
    initialFilter: OrderStatus?,
    onOrderClick: (ServiceOrder) -> Unit,
    onPlaceOrderClick: () -> Unit
) {
    val accents = LocalVortexAccents.current
    var selectedFilter by remember(initialFilter) { mutableStateOf(initialFilter) }
    val filters = listOf<Pair<String, OrderStatus?>>(
        "All" to null,
        "Pending" to OrderStatus.PENDING,
        "Confirmed" to OrderStatus.CONFIRMED,
        "In Progress" to OrderStatus.IN_PROGRESS,
        "Completed" to OrderStatus.COMPLETED,
        "Rejected" to OrderStatus.REJECTED,
    )
    val filtered = remember(orders, selectedFilter) {
        if (selectedFilter == null) orders else orders.filter { it.parsedStatus == selectedFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("My Orders", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "${orders.size} total • Real-time status sync",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accents.primary.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, accents.primary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .height(48.dp)
                        .clickable(onClick = onPlaceOrderClick)
                        .testTag("orders_new_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "New order", tint = accents.secondary, modifier = Modifier.size(18.dp))
                        Text("New Order", style = MaterialTheme.typography.labelLarge, color = accents.secondary)
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { (label, status) ->
                    val selected = selectedFilter == status
                    val count = if (status == null) orders.size else orders.count { it.parsedStatus == status }
                    FilterChip(
                        selected = selected,
                        onClick = { selectedFilter = status },
                        label = { Text("$label ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accents.primary.copy(alpha = 0.22f),
                            selectedLabelColor = accents.secondary
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Outlined.ReceiptLong,
                    title = if (selectedFilter == null) "No orders yet" else "No ${selectedFilter?.label?.lowercase()} orders",
                    subtitle = "Browse digital services and submit your first project brief to start tracking.",
                    actionLabel = "Place New Order",
                    onAction = onPlaceOrderClick
                )
            }
        } else {
            items(filtered, key = { it.id }) { order ->
                OrderSummaryCard(order = order, onClick = { onOrderClick(order) })
            }
        }
    }
}

@Composable
fun OrderSummaryCard(
    order: ServiceOrder,
    showCustomerName: Boolean = false,
    onClick: () -> Unit
) {
    val accents = LocalVortexAccents.current
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_card_${order.id}"),
        cornerRadius = 18.dp,
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    order.orderCode,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accents.secondary
                )
                StatusBadge(status = order.parsedStatus)
            }
            Text(
                order.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                buildString {
                    append(order.serviceName)
                    if (showCustomerName && order.customerName.isNotBlank()) {
                        append(" • ")
                        append(order.customerName)
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    formatShortDate(order.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (order.expectedDelivery.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Outlined.CalendarMonth,
                            contentDescription = "ETA",
                            tint = StatusCompleted,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            "ETA: ${order.expectedDelivery}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusCompleted
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OrderDetailScreen(
    order: ServiceOrder,
    messagesFlow: Flow<List<OrderMessage>>,
    onBack: () -> Unit,
    onRequestCancel: (ServiceOrder) -> Unit,
    onSubmitFeedback: (String, Int, String) -> Unit,
    onSendMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val accents = LocalVortexAccents.current
    val messages by messagesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var messageDraft by remember { mutableStateOf("") }
    var showCancelDialog by remember { mutableStateOf(false) }
    var ratingDraft by remember(order.id) { mutableIntStateOf(order.rating?.toInt() ?: 5) }
    var feedbackDraft by remember(order.id) { mutableStateOf(order.feedback) }

    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("Request Cancellation?") },
            text = { Text("The admin team will review your cancellation request for ${order.orderCode}.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRejected),
                    onClick = {
                        showCancelDialog = false
                        onRequestCancel(order)
                    }
                ) { Text("Send Request") }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) { Text("Keep Order") }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("order_detail_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(order.orderCode, style = MaterialTheme.typography.titleLarge, color = accents.secondary)
                Text(order.serviceName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            StatusBadge(status = order.parsedStatus)
            Spacer(Modifier.width(8.dp))
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Order Header Card
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(order.title, style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Submitted ${formatTimestamp(order.createdAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (order.expectedDelivery.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StatusCompleted.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    "Expected Delivery: ${order.expectedDelivery}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StatusCompleted,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        if (order.adminMessage.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = accents.primary.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, accents.primary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Admin Update", style = MaterialTheme.typography.labelSmall, color = accents.secondary)
                                    Text(order.adminMessage, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }

            // Progress Timeline
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Live Progress Timeline", style = MaterialTheme.typography.titleMedium)
                        OrderTimelineView(status = order.parsedStatus, rejectionReason = order.rejectionReason)
                    }
                }
            }

            // Project Brief
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Project Requirements", style = MaterialTheme.typography.titleMedium)
                        Text(order.requirements, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (order.instructions.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text("Additional Instructions", style = MaterialTheme.typography.titleSmall)
                            Text(order.instructions, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (order.referenceLinks.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text("Reference Links", style = MaterialTheme.typography.titleSmall)
                            order.referenceLinks.forEach { link ->
                                Text(link, style = MaterialTheme.typography.bodySmall, color = accents.secondary)
                            }
                        }
                        if (order.attachments.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text("Attachments", style = MaterialTheme.typography.titleSmall)
                            order.attachments.forEach { entry ->
                                val parts = entry.split("|")
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp), tint = accents.secondary)
                                    Text(
                                        "${parts.getOrNull(0) ?: "File"} (${parts.getOrNull(2).orEmpty()})",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Cancel button for active pending/confirmed orders
            if (order.parsedStatus == OrderStatus.PENDING || order.parsedStatus == OrderStatus.CONFIRMED) {
                item {
                    OutlinedButton(
                        onClick = { showCancelDialog = true },
                        border = BorderStroke(1.dp, StatusRejected.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRejected),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Request Cancellation")
                    }
                }
            }

            // Feedback & Rating for Completed orders
            if (order.parsedStatus == OrderStatus.COMPLETED) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = StatusPending.copy(alpha = 0.4f)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Rate This Delivery", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                (1..5).forEach { star ->
                                    IconButton(onClick = { ratingDraft = star }) {
                                        Icon(
                                            imageVector = if (star <= ratingDraft) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                            contentDescription = "Rate $star stars",
                                            tint = StatusPending,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = feedbackDraft,
                                onValueChange = { feedbackDraft = it },
                                label = { Text("Share your review (optional)") },
                                minLines = 2,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { onSubmitFeedback(order.id, ratingDraft, feedbackDraft) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (order.rating != null) "Update Feedback" else "Submit Feedback")
                            }
                        }
                    }
                }
            }

            // In-Order Private Discussion
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Forum, contentDescription = null, tint = accents.secondary)
                    Text("Order Discussion (${messages.size})", style = MaterialTheme.typography.titleMedium)
                }
            }

            if (messages.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                        Text(
                            "No messages yet. Ask a question or share clarifications directly with the engineering team.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    ChatBubble(message = msg, isMine = msg.senderRole == "CUSTOMER")
                }
            }
        }

        // Composer
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = messageDraft,
                    onValueChange = { messageDraft = it },
                    placeholder = { Text("Message admin about this order...") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val txt = messageDraft.trim()
                        if (txt.isNotEmpty()) {
                            onSendMessage(txt)
                            messageDraft = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(accents.heroBrush)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send message", tint = Color.White)
                }
            }
        }
    }
}

@Composable
fun ChatBubble(message: OrderMessage, isMine: Boolean) {
    val accents = LocalVortexAccents.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .clip(
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isMine) 16.dp else 4.dp,
                        bottomEnd = if (isMine) 4.dp else 16.dp
                    )
                )
                .background(
                    if (isMine) accents.primary.copy(alpha = 0.24f)
                    else MaterialTheme.colorScheme.surfaceContainerHigh
                )
                .border(
                    1.dp,
                    if (isMine) accents.primary.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isMine) 16.dp else 4.dp,
                        bottomEnd = if (isMine) 4.dp else 16.dp
                    )
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    if (message.senderRole == "ADMIN") "Admin Team" else message.senderName,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (message.senderRole == "ADMIN") accents.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(message.text, style = MaterialTheme.typography.bodyMedium)
                Text(
                    formatTimestamp(message.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
