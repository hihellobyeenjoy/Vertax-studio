package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ServiceItem
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientPrimaryButton
import com.example.ui.components.parseHexColor
import com.example.ui.components.serviceIcon
import com.example.ui.theme.LocalVortexAccents
import com.example.ui.theme.StatusCompleted
import com.example.ui.theme.StatusRejected

@Composable
fun ServiceDetailScreen(
    service: ServiceItem,
    onBack: () -> Unit,
    onPlaceOrder: (ServiceItem) -> Unit
) {
    BackHandler(onBack = onBack)
    val accents = LocalVortexAccents.current
    val accent = parseHexColor(service.accentHex, accents.primary)

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("service_detail_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Service Details",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(accent.copy(alpha = 0.25f), MaterialTheme.colorScheme.surfaceContainer)
                            )
                        )
                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(accent.copy(alpha = 0.2f))
                                    .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(18.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    serviceIcon(service.iconKey),
                                    contentDescription = service.name,
                                    tint = accent,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    service.category.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                                Text(
                                    service.name,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Text(
                            service.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (service.priceLabel.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = accent.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        service.priceLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                            if (service.deliveryTime.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.AccessTime,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp),
                                            tint = accents.secondary
                                        )
                                        Text(
                                            "Est. ${service.deliveryTime}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (service.features.isNotEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Verified, contentDescription = null, tint = StatusCompleted, modifier = Modifier.size(20.dp))
                                Text("What's Included", style = MaterialTheme.typography.titleMedium)
                            }
                            service.features.forEach { feat ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(16.dp)
                                    )
                                    Text(
                                        feat,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (service.requirements.isNotEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.Checklist, contentDescription = null, tint = accents.secondary, modifier = Modifier.size(20.dp))
                                Text("Recommended Requirements", style = MaterialTheme.typography.titleMedium)
                            }
                            service.requirements.forEach { req ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 7.dp)
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(accents.secondary)
                                    )
                                    Text(
                                        req,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                GradientPrimaryButton(
                    text = "Place Order for ${service.name.substringBefore(" Development").substringBefore(" Systems")}",
                    leadingIcon = Icons.Rounded.RocketLaunch,
                    testTag = "service_detail_place_order_btn",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onPlaceOrder(service) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaceOrderScreen(
    services: List<ServiceItem>,
    initialService: ServiceItem?,
    isSubmitting: Boolean,
    onBack: () -> Unit,
    onSubmit: (
        service: ServiceItem,
        title: String,
        requirements: String,
        instructions: String,
        links: List<String>,
        attachments: List<String>
    ) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val accents = LocalVortexAccents.current
    val activeServices = remember(services) { services.filter { it.active } }

    var selectedService by remember(initialService, activeServices) {
        mutableStateOf(initialService ?: activeServices.firstOrNull())
    }
    var serviceDropdownExpanded by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var requirements by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("") }
    var linkDraft by remember { mutableStateOf("") }
    val links = remember { mutableStateListOf<String>() }
    val attachments = remember { mutableStateListOf<String>() }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android document picker (images, PDFs, ZIPs, text)
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        uris.forEach { uri ->
            if (attachments.size >= 8) {
                validationError = "Maximum 8 attachments allowed per order."
                return@forEach
            }
            var fileName = "document"
            var fileSize = 0L
            runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (cursor.moveToFirst()) {
                        if (nameIdx >= 0) fileName = cursor.getString(nameIdx) ?: "attachment"
                        if (sizeIdx >= 0) fileSize = cursor.getLong(sizeIdx)
                    }
                }
            }
            val sizeMb = fileSize / (1024f * 1024f)
            if (fileSize > 15L * 1024L * 1024L) {
                validationError = "$fileName exceeds 15 MB limit."
            } else {
                val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
                val sizeLabel = if (sizeMb >= 0.1f) String.format("%.1f MB", sizeMb) else "${(fileSize / 1024).coerceAtLeast(1)} KB"
                attachments.add("$fileName|$mime|$sizeLabel|${uri.toString().take(120)}")
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("place_order_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Place New Order", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Submitted securely to Firestore in real time",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (isSubmitting) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = accents.secondary
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ExposedDropdownMenuBox(
                    expanded = serviceDropdownExpanded,
                    onExpandedChange = { serviceDropdownExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedService?.name ?: "Select a service",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Selected Service *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = serviceDropdownExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = serviceDropdownExpanded,
                        onDismissRequest = { serviceDropdownExpanded = false }
                    ) {
                        activeServices.forEach { svc ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(svc.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                        Text(svc.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                },
                                onClick = {
                                    selectedService = svc
                                    serviceDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        validationError = null
                    },
                    label = { Text("Order Title / Project Name *") },
                    placeholder = { Text("e.g., Subscription Billing Telegram Bot") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_title_input")
                )
            }

            item {
                OutlinedTextField(
                    value = requirements,
                    onValueChange = {
                        requirements = it
                        validationError = null
                    },
                    label = { Text("Detailed Project Requirements *") },
                    placeholder = { Text("Describe features, user roles, integrations, target platform, and expected behavior...") },
                    minLines = 5,
                    maxLines = 10,
                    supportingText = {
                        Text(
                            "${requirements.trim().length} / 4000 chars (minimum 10 required)",
                            color = if (requirements.trim().length >= 10) StatusCompleted else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_requirements_input")
                )
            }

            item {
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Additional Instructions (Optional)") },
                    placeholder = { Text("Preferred tech stack, deadline notes, design style...") },
                    minLines = 2,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_instructions_input")
                )
            }

            // Reference Links
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Reference Links (Optional)", style = MaterialTheme.typography.titleSmall)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = linkDraft,
                                onValueChange = { linkDraft = it },
                                placeholder = { Text("https://...") },
                                leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    val clean = linkDraft.trim()
                                    if (clean.isNotEmpty() && links.size < 10) {
                                        links.add(clean)
                                        linkDraft = ""
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accents.primary.copy(alpha = 0.2f))
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add link", tint = accents.secondary)
                            }
                        }
                        if (links.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(links.toList()) { link ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                link.take(28),
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "Remove link",
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable { links.remove(link) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // File Attachments (zero-permission document picker)
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Attachments (${attachments.size}/8)", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Images, PDF, ZIP, docs • max 15 MB each",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    filePicker.launch(
                                        arrayOf("image/*", "application/pdf", "application/zip", "text/plain")
                                    )
                                }
                            ) {
                                Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Attach")
                            }
                        }
                        if (attachments.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                attachments.toList().forEach { entry ->
                                    val parts = entry.split("|")
                                    val name = parts.getOrNull(0) ?: "file"
                                    val sizeLabel = parts.getOrNull(2) ?: ""
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Outlined.AttachFile,
                                                contentDescription = null,
                                                tint = accents.secondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(name, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(sizeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            IconButton(onClick = { attachments.remove(entry) }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Remove attachment", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                            Text(
                                "Note: File metadata is saved with your order. Enable Firebase Storage from SETUP_GUIDE.md for cross-device binary cloud upload.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (validationError != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusRejected.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, StatusRejected.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            validationError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusRejected,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            item {
                GradientPrimaryButton(
                    text = "Submit Order Securely",
                    leadingIcon = Icons.Rounded.RocketLaunch,
                    loading = isSubmitting,
                    enabled = !isSubmitting,
                    testTag = "submit_order_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val svc = selectedService
                        when {
                            svc == null -> validationError = "Please select a service."
                            title.trim().length < 3 -> validationError = "Project title must be at least 3 characters."
                            requirements.trim().length < 10 -> validationError = "Detailed project requirements are required (min 10 characters)."
                            else -> onSubmit(
                                svc,
                                title,
                                requirements,
                                instructions,
                                links.toList(),
                                attachments.toList()
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun OrderConfirmationScreen(
    orderCode: String,
    onViewOrders: () -> Unit,
    onGoHome: () -> Unit
) {
    BackHandler(onBack = onGoHome)
    val context = LocalContext.current
    val accents = LocalVortexAccents.current
    var copied by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(92.dp)
                .clip(CircleShape)
                .background(StatusCompleted.copy(alpha = 0.16f))
                .border(2.dp, StatusCompleted.copy(alpha = 0.55f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.CheckCircle,
                contentDescription = "Order Confirmed",
                tint = StatusCompleted,
                modifier = Modifier.size(54.dp)
            )
        }
        Spacer(Modifier.height(22.dp))
        Text(
            "Order Received!",
            style = MaterialTheme.typography.displayMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Your request is now live in the admin review queue. You will receive instant updates as status changes.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        GlassCard(
            cornerRadius = 18.dp,
            borderColor = accents.secondary.copy(alpha = 0.45f),
            onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("Order ID", orderCode))
                copied = true
            }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    Text(
                        "ORDER ID",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        orderCode,
                        style = MaterialTheme.typography.titleLarge,
                        color = accents.secondary
                    )
                }
                Icon(
                    Icons.Outlined.ContentCopy,
                    contentDescription = "Copy Order ID",
                    tint = if (copied) StatusCompleted else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (copied) {
            Spacer(Modifier.height(6.dp))
            Text("Copied to clipboard", style = MaterialTheme.typography.labelSmall, color = StatusCompleted)
        }
        Spacer(Modifier.height(32.dp))
        GradientPrimaryButton(
            text = "Track My Order",
            modifier = Modifier.fillMaxWidth(),
            testTag = "confirmation_track_btn",
            onClick = onViewOrders
        )
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onGoHome,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text("Back to Marketplace")
        }
    }
}
