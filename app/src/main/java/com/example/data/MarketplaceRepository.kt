package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class MarketplaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun nowLabel(): String =
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date())

    private fun shortCode(prefix: String): String {
        val date = SimpleDateFormat("yyMMdd", Locale.US).format(Date())
        val rand = UUID.randomUUID().toString().replace("-", "").take(4).uppercase(Locale.US)
        return "$prefix-$date-$rand"
    }

    private fun customerCode(uid: String): String {
        val suffix = uid.filter { it.isLetterOrDigit() }.takeLast(6).uppercase(Locale.US).ifEmpty {
            UUID.randomUUID().toString().take(6).uppercase(Locale.US)
        }
        return "VTX-$suffix"
    }

    private fun <T> Flow<T>.logAndRethrow(op: OperationType, path: String, expectedUid: String): Flow<T> =
        catch { error ->
            val ffe = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (ffe == null && error is CancellationException) throw error
            val toLog = ffe ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- ADMIN ROLE CHECK (Verified via Firestore /admins/{uid} or verified email claim) ---
    suspend fun checkIsAdmin(uid: String, email: String?, emailVerified: Boolean): Boolean {
        if (emailVerified && email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)) {
            return true
        }
        return try {
            val snap = db.collection("admins").document(uid).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    // --- REAL-TIME STREAMS ---
    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snap ->
                snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logAndRethrow(OperationType.GET, "users/$userId", userId)

    fun observeAppConfig(currentUid: String): Flow<AppConfig> =
        db.collection("app_config").document("global")
            .snapshots()
            .map { snap ->
                snap.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: AppConfig()
            }
            .logAndRethrow(OperationType.GET, "app_config/global", currentUid)

    fun observeServices(currentUid: String): Flow<List<ServiceItem>> =
        db.collection("services")
            .snapshots()
            .map { snap ->
                snap.toObjects(ServiceItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }
            .logAndRethrow(OperationType.LIST, "services", currentUid)

    fun observeBanners(currentUid: String): Flow<List<PromoBanner>> =
        db.collection("banners")
            .snapshots()
            .map { snap ->
                snap.toObjects(PromoBanner::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }
            .logAndRethrow(OperationType.LIST, "banners", currentUid)

    fun observeCustomerOrders(userId: String): Flow<List<ServiceOrder>> =
        db.collection("orders")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(ServiceOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "orders", userId)

    fun observeAllOrders(adminUid: String): Flow<List<ServiceOrder>> =
        db.collection("orders")
            .snapshots()
            .map { snap ->
                snap.toObjects(ServiceOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "orders", adminUid)

    fun observeOrderMessages(orderId: String, orderOwnerId: String, isAdmin: Boolean, currentUid: String): Flow<List<OrderMessage>> {
        val baseRef = db.collection("orders").document(orderId).collection("messages")
        val query = if (isAdmin) baseRef else baseRef.whereEqualTo("orderOwnerId", orderOwnerId)
        return query.snapshots()
            .map { snap ->
                snap.toObjects(OrderMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "orders/$orderId/messages", currentUid)
    }

    fun observeCustomerNotifications(userId: String): Flow<List<AppNotification>> =
        db.collection("notifications")
            .whereIn("recipientId", listOf(userId, "ALL"))
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "notifications", userId)

    fun observeAllNotifications(adminUid: String): Flow<List<AppNotification>> =
        db.collection("notifications")
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "notifications", adminUid)

    fun observeAllUsers(adminUid: String): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .logAndRethrow(OperationType.LIST, "users", adminUid)

    fun observeAdminNote(orderId: String, adminUid: String): Flow<AdminOrderNote?> =
        db.collection("admin_order_notes").document(orderId)
            .snapshots()
            .map { snap ->
                snap.toObject(AdminOrderNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .logAndRethrow(OperationType.GET, "admin_order_notes/$orderId", adminUid)

    // --- USER ACCOUNT OPERATIONS ---
    suspend fun ensureUserProfile(
        displayNameFallback: String,
        emailFallback: String,
        photoUrlFallback: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "customerCode" to customerCode(uid),
                    "displayName" to displayNameFallback.trim().ifBlank { "Customer" }.take(80),
                    "phoneNumber" to "",
                    "countryCode" to "+91",
                    "email" to emailFallback.trim().take(120),
                    "photoUrl" to photoUrlFallback.trim().take(500),
                    "accountStatus" to "ACTIVE",
                    "soundAlerts" to true,
                    "darkTheme" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                ref.set(payload).await()
            } else {
                ref.update(
                    mapOf(
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        phoneNumber: String,
        countryCode: String,
        email: String,
        soundAlerts: Boolean,
        darkTheme: Boolean,
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val cleanName = displayName.trim().ifBlank { "Customer" }.take(80)
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "phoneNumber" to phoneNumber.trim().take(24),
                    "countryCode" to countryCode.trim().take(8),
                    "email" to email.trim().take(120),
                    "soundAlerts" to soundAlerts,
                    "darkTheme" to darkTheme,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(soundAlerts: Boolean? = null, darkTheme: Boolean? = null): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            soundAlerts?.let { updates["soundAlerts"] = it }
            darkTheme?.let { updates["darkTheme"] = it }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- CUSTOMER ORDER OPERATIONS ---
    suspend fun placeOrder(
        profile: UserProfile?,
        service: ServiceItem,
        title: String,
        requirements: String,
        instructions: String,
        referenceLinks: List<String>,
        attachments: List<String>,
    ): Result<String> {
        var path = "orders"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanReq = requirements.trim()
            require(cleanTitle.length >= 3) { "Please enter a project title (at least 3 characters)." }
            require(cleanReq.length >= 10) { "Detailed project requirements are required (at least 10 characters)." }

            val orderRef = db.collection("orders").document()
            path = orderRef.path
            val orderCode = shortCode("ORD")
            val customerName = (profile?.displayName?.ifBlank { null }
                ?: auth.currentUser?.displayName?.ifBlank { null } ?: "Customer").take(80)
            val customerPhone = buildString {
                if (!profile?.phoneNumber.isNullOrBlank()) {
                    append(profile?.countryCode.orEmpty())
                    append(profile?.phoneNumber.orEmpty())
                }
            }.take(30)
            val customerEmail = (profile?.email?.ifBlank { null } ?: auth.currentUser?.email.orEmpty()).take(120)

            val payload = mapOf(
                "orderCode" to orderCode,
                "userId" to uid,
                "customerName" to customerName,
                "customerPhone" to customerPhone,
                "customerEmail" to customerEmail,
                "serviceId" to service.id.ifBlank { "custom" },
                "serviceName" to service.name.take(100),
                "serviceCategory" to service.category.take(80),
                "title" to cleanTitle.take(120),
                "requirements" to cleanReq.take(4000),
                "instructions" to instructions.trim().take(2000),
                "referenceLinks" to referenceLinks.map { it.trim() }.filter { it.isNotEmpty() }.take(10),
                "attachments" to attachments.take(8),
                "status" to OrderStatus.PENDING.name,
                "timeline" to listOf("SUBMITTED|Order submitted and queued for review|${nowLabel()}"),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            orderRef.set(payload).await()

            // Emit real-time admin alert
            val notifRef = db.collection("notifications").document()
            notifRef.set(
                mapOf(
                    "recipientId" to "ADMINS",
                    "title" to "New Order: $orderCode",
                    "body" to "$customerName ordered ${service.name} — $cleanTitle",
                    "type" to "NEW_ORDER",
                    "orderId" to orderRef.id,
                    "soundKey" to "new_order",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            Result.success(orderCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun requestOrderCancellation(order: ServiceOrder): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val uid = requireUserId()
            require(order.userId == uid) { "Only the order owner can request cancellation." }
            val newTimeline = (order.timeline + "CANCEL_REQUESTED|Cancellation requested by customer|${nowLabel()}").takeLast(20)
            db.collection("orders").document(order.id).update(
                mapOf(
                    "status" to OrderStatus.CANCEL_REQUESTED.name,
                    "timeline" to newTimeline,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            db.collection("notifications").document().set(
                mapOf(
                    "recipientId" to "ADMINS",
                    "title" to "Cancellation Request: ${order.orderCode}",
                    "body" to "${order.customerName} requested cancellation for ${order.title}.",
                    "type" to "CANCEL_REQUEST",
                    "orderId" to order.id,
                    "soundKey" to "order_rejected",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitOrderFeedback(orderId: String, rating: Int, feedback: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            require(rating in 1..5) { "Rating must be between 1 and 5." }
            db.collection("orders").document(orderId).update(
                mapOf(
                    "rating" to rating.toLong(),
                    "feedback" to feedback.trim().take(600),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendOrderMessage(
        order: ServiceOrder,
        senderName: String,
        isAdmin: Boolean,
        text: String,
        attachmentName: String = "",
        attachmentMeta: String = ""
    ): Result<Unit> {
        val path = "orders/${order.id}/messages"
        return try {
            val uid = requireUserId()
            val clean = text.trim()
            require(clean.isNotEmpty()) { "Message cannot be empty." }
            val payload = mutableMapOf<String, Any>(
                "orderOwnerId" to order.userId,
                "senderId" to uid,
                "senderName" to senderName.ifBlank { if (isAdmin) "Admin Team" else "Customer" }.take(80),
                "senderRole" to if (isAdmin) "ADMIN" else "CUSTOMER",
                "text" to clean.take(2000),
                "readByAdmin" to isAdmin,
                "readByCustomer" to !isAdmin,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            if (attachmentName.isNotBlank()) {
                payload["attachmentName"] = attachmentName.take(160)
                payload["attachmentMeta"] = attachmentMeta.take(200)
            }
            db.collection("orders").document(order.id).collection("messages").document().set(payload).await()

            val targetRecipient = if (isAdmin) order.userId else "ADMINS"
            db.collection("notifications").document().set(
                mapOf(
                    "recipientId" to targetRecipient,
                    "title" to if (isAdmin) "New Reply on ${order.orderCode}" else "Customer Message on ${order.orderCode}",
                    "body" to clean.take(160),
                    "type" to "SUPPORT_MESSAGE",
                    "orderId" to order.id,
                    "soundKey" to "support_message",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId).update("read", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN CATALOG BOOTSTRAP & MANAGEMENT ---
    suspend fun seedCatalogIfEmpty(): Result<Unit> {
        return try {
            requireUserId()
            val svcSnap = db.collection("services").get().await()
            if (svcSnap.isEmpty) {
                val batch = db.batch()
                CatalogSeedData.initialServices.forEach { s ->
                    val ref = db.collection("services").document(s.id)
                    batch.set(
                        ref,
                        mapOf(
                            "name" to s.name,
                            "category" to s.category,
                            "description" to s.description,
                            "features" to s.features,
                            "requirements" to s.requirements,
                            "priceLabel" to s.priceLabel,
                            "deliveryTime" to s.deliveryTime,
                            "iconKey" to s.iconKey,
                            "accentHex" to s.accentHex,
                            "active" to true,
                            "featured" to s.featured,
                            "sortOrder" to s.sortOrder,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                batch.commit().await()
            }

            val bannerSnap = db.collection("banners").get().await()
            if (bannerSnap.isEmpty) {
                val batch = db.batch()
                CatalogSeedData.initialBanners.forEach { b ->
                    val ref = db.collection("banners").document(b.id)
                    batch.set(
                        ref,
                        mapOf(
                            "title" to b.title,
                            "subtitle" to b.subtitle,
                            "badge" to b.badge,
                            "imageKey" to b.imageKey,
                            "actionUrl" to b.actionUrl,
                            "active" to true,
                            "sortOrder" to b.sortOrder,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                batch.commit().await()
            }

            val configSnap = db.collection("app_config").document("global").get().await()
            if (!configSnap.exists()) {
                saveAppConfig(AppConfig())
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "services")
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        order: ServiceOrder,
        newStatus: OrderStatus,
        expectedDelivery: String = order.expectedDelivery,
        adminMessage: String = "",
        rejectionReason: String = ""
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            requireUserId()
            if (newStatus == OrderStatus.REJECTED) {
                require(rejectionReason.trim().isNotEmpty()) { "A rejection reason is required." }
            }
            val noteText = when {
                newStatus == OrderStatus.REJECTED -> "Rejected: ${rejectionReason.trim()}"
                adminMessage.isNotBlank() -> adminMessage.trim()
                newStatus == OrderStatus.CONFIRMED && expectedDelivery.isNotBlank() -> "Confirmed • ETA: $expectedDelivery"
                else -> "Status updated to ${newStatus.label}"
            }
            val newTimeline = (order.timeline + "${newStatus.name}|$noteText|${nowLabel()}").takeLast(20)
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "timeline" to newTimeline,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (expectedDelivery.isNotBlank()) updates["expectedDelivery"] = expectedDelivery.trim().take(60)
            if (adminMessage.isNotBlank()) updates["adminMessage"] = adminMessage.trim().take(1000)
            if (rejectionReason.isNotBlank()) updates["rejectionReason"] = rejectionReason.trim().take(1000)
            db.collection("orders").document(order.id).update(updates).await()

            val (notifType, soundKey, notifTitle) = when (newStatus) {
                OrderStatus.CONFIRMED -> Triple("ORDER_CONFIRMED", "order_confirmed", "Order Confirmed: ${order.orderCode}")
                OrderStatus.REJECTED -> Triple("ORDER_REJECTED", "order_rejected", "Order Rejected: ${order.orderCode}")
                OrderStatus.IN_PROGRESS -> Triple("ORDER_PROGRESS", "order_progress", "Work Started: ${order.orderCode}")
                OrderStatus.COMPLETED -> Triple("ORDER_COMPLETED", "order_completed", "Order Completed: ${order.orderCode}")
                else -> Triple("ORDER_PROGRESS", "default", "Order Update: ${order.orderCode}")
            }
            db.collection("notifications").document().set(
                mapOf(
                    "recipientId" to order.userId,
                    "title" to notifTitle,
                    "body" to noteText.take(780),
                    "type" to notifType,
                    "orderId" to order.id,
                    "soundKey" to soundKey,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAdminOrderNote(orderId: String, note: String): Result<Unit> {
        val path = "admin_order_notes/$orderId"
        return try {
            val uid = requireUserId()
            db.collection("admin_order_notes").document(orderId).set(
                mapOf(
                    "note" to note.trim().take(3000),
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertService(service: ServiceItem): Result<Unit> {
        val isNew = service.id.isBlank()
        val ref = if (isNew) db.collection("services").document() else db.collection("services").document(service.id)
        return try {
            requireUserId()
            val payload = mutableMapOf<String, Any>(
                "name" to service.name.trim().take(80),
                "category" to service.category.trim().take(80),
                "description" to service.description.trim().take(1500),
                "features" to service.features.map { it.trim() }.filter { it.isNotEmpty() }.take(12),
                "requirements" to service.requirements.map { it.trim() }.filter { it.isNotEmpty() }.take(12),
                "priceLabel" to service.priceLabel.trim().take(60),
                "deliveryTime" to service.deliveryTime.trim().take(60),
                "iconKey" to service.iconKey.ifBlank { "code" }.take(40),
                "accentHex" to service.accentHex.ifBlank { "#8B5CF6" }.take(16),
                "active" to service.active,
                "featured" to service.featured,
                "sortOrder" to service.sortOrder.coerceIn(0, 10000),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun toggleServiceActive(serviceId: String, active: Boolean): Result<Unit> {
        val path = "services/$serviceId"
        return try {
            requireUserId()
            db.collection("services").document(serviceId).update(
                mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteService(serviceId: String): Result<Unit> {
        val path = "services/$serviceId"
        return try {
            requireUserId()
            db.collection("services").document(serviceId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertBanner(banner: PromoBanner): Result<Unit> {
        val isNew = banner.id.isBlank()
        val ref = if (isNew) db.collection("banners").document() else db.collection("banners").document(banner.id)
        return try {
            requireUserId()
            val payload = mutableMapOf<String, Any>(
                "title" to banner.title.trim().take(80),
                "subtitle" to banner.subtitle.trim().take(200),
                "badge" to banner.badge.trim().take(40),
                "imageKey" to banner.imageKey.ifBlank { "bots" }.take(60),
                "imageUrl" to banner.imageUrl.trim().take(500),
                "actionUrl" to banner.actionUrl.trim().take(500),
                "active" to banner.active,
                "sortOrder" to banner.sortOrder.coerceIn(0, 1000),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun toggleBannerActive(bannerId: String, active: Boolean): Result<Unit> {
        val path = "banners/$bannerId"
        return try {
            requireUserId()
            db.collection("banners").document(bannerId).update(
                mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBanner(bannerId: String): Result<Unit> {
        val path = "banners/$bannerId"
        return try {
            requireUserId()
            db.collection("banners").document(bannerId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun sendNotificationToRecipients(
        recipientIds: List<String>,
        title: String,
        body: String,
        type: String = "BROADCAST",
        soundKey: String = "default"
    ): Result<Int> {
        return try {
            requireUserId()
            val cleanTitle = title.trim()
            val cleanBody = body.trim()
            require(cleanTitle.isNotEmpty() && cleanBody.isNotEmpty()) { "Title and message are required." }
            val targets = recipientIds.distinct().ifEmpty { listOf("ALL") }
            val batch = db.batch()
            targets.take(400).forEach { target ->
                val ref = db.collection("notifications").document()
                batch.set(
                    ref,
                    mapOf(
                        "recipientId" to target,
                        "title" to cleanTitle.take(120),
                        "body" to cleanBody.take(800),
                        "type" to type,
                        "soundKey" to soundKey,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(targets.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
            Result.failure(e)
        }
    }

    suspend fun updateUserAccountStatus(userId: String, status: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            requireUserId()
            db.collection("users").document(userId).update(
                mapOf(
                    "accountStatus" to status,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAppConfig(config: AppConfig): Result<Unit> {
        val path = "app_config/global"
        return try {
            requireUserId()
            val payload = mapOf(
                "appName" to config.appName.trim().ifBlank { "Vortex Studio" }.take(40),
                "tagline" to config.tagline.trim().take(100),
                "announcement" to config.announcement.trim().take(240),
                "announcementEnabled" to config.announcementEnabled,
                "maintenanceMode" to config.maintenanceMode,
                "maintenanceMessage" to config.maintenanceMessage.trim().take(240),
                "minAppVersion" to config.minAppVersion.trim().take(20),
                "latestAppVersion" to config.latestAppVersion.trim().take(20),
                "forceUpdate" to config.forceUpdate,
                "accentPreset" to config.accentPreset.ifBlank { "VIOLET_CYAN" },
                "whatsapp" to config.whatsapp.trim().take(120),
                "whatsappEnabled" to config.whatsappEnabled,
                "telegram" to config.telegram.trim().take(120),
                "telegramEnabled" to config.telegramEnabled,
                "supportEmail" to config.supportEmail.trim().take(120),
                "supportEmailEnabled" to config.supportEmailEnabled,
                "supportPhone" to config.supportPhone.trim().take(40),
                "supportPhoneEnabled" to config.supportPhoneEnabled,
                "websiteUrl" to config.websiteUrl.trim().take(200),
                "websiteEnabled" to config.websiteEnabled,
                "supportMessage" to config.supportMessage.trim().take(400),
                "privacyPolicy" to config.privacyPolicy.trim().take(4000),
                "termsText" to config.termsText.trim().take(4000),
                "admobBannerId" to config.admobBannerId.trim().take(120),
                "admobEnabled" to config.admobEnabled,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("app_config").document("global").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun buildOrdersCsvReport(orders: List<ServiceOrder>): String {
        val sb = StringBuilder()
        sb.appendLine("OrderCode,Date,CustomerName,Phone,Email,Service,Category,Title,Status,ExpectedDelivery,Rating")
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        orders.forEach { o ->
            val dt = o.createdAt?.toDate()?.let { fmt.format(it) }.orEmpty()
            fun esc(s: String) = "\"${s.replace("\"", "\"\"").replace("\n", " ")}\""
            sb.appendLine(
                listOf(
                    esc(o.orderCode),
                    esc(dt),
                    esc(o.customerName),
                    esc(o.customerPhone),
                    esc(o.customerEmail),
                    esc(o.serviceName),
                    esc(o.serviceCategory),
                    esc(o.title),
                    esc(o.status),
                    esc(o.expectedDelivery),
                    esc(o.rating?.toString().orEmpty())
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    companion object {
        const val BOOTSTRAP_ADMIN_EMAIL = "mahirgamesacc@gmail.com"
    }
}
