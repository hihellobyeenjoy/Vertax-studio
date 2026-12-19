package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class OrderStatus(val label: String) {
    PENDING("Pending"),
    CONFIRMED("Confirmed"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    REJECTED("Rejected"),
    CANCEL_REQUESTED("Cancel Requested");

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerCode: String = "",
    val displayName: String = "",
    val phoneNumber: String = "",
    val countryCode: String = "+91",
    val email: String = "",
    val photoUrl: String = "",
    val accountStatus: String = "ACTIVE",
    val soundAlerts: Boolean = true,
    val darkTheme: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    @ServerTimestamp val lastActiveAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ServiceItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = "",
    val description: String = "",
    val features: List<String> = emptyList(),
    val requirements: List<String> = emptyList(),
    val priceLabel: String = "",
    val deliveryTime: String = "",
    val iconKey: String = "code",
    val accentHex: String = "#8B5CF6",
    val active: Boolean = true,
    val featured: Boolean = false,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PromoBanner(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val badge: String = "",
    val imageKey: String = "bots",
    val imageUrl: String = "",
    val actionUrl: String = "",
    val active: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ServiceOrder(
    @DocumentId val id: String = "",
    val orderCode: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerEmail: String = "",
    val serviceId: String = "",
    val serviceName: String = "",
    val serviceCategory: String = "",
    val title: String = "",
    val requirements: String = "",
    val instructions: String = "",
    val referenceLinks: List<String> = emptyList(),
    val attachments: List<String> = emptyList(),
    val status: String = OrderStatus.PENDING.name,
    val expectedDelivery: String = "",
    val adminMessage: String = "",
    val rejectionReason: String = "",
    val rating: Long? = null,
    val feedback: String = "",
    val timeline: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedStatus: OrderStatus get() = OrderStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class OrderMessage(
    @DocumentId val id: String = "",
    val orderOwnerId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = "CUSTOMER",
    val text: String = "",
    val attachmentName: String = "",
    val attachmentMeta: String = "",
    val readByAdmin: Boolean = false,
    val readByCustomer: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AdminOrderNote(
    @DocumentId val id: String = "",
    val note: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "BROADCAST",
    val orderId: String = "",
    val soundKey: String = "default",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "global",
    val appName: String = "Vortex Studio",
    val tagline: String = "Engineering Digital Excellence",
    val announcement: String = "Priority delivery slots open for AI & Automation builds this week.",
    val announcementEnabled: Boolean = false,
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "We are upgrading our systems. Please check back shortly.",
    val minAppVersion: String = "1.0.0",
    val latestAppVersion: String = "1.0.0",
    val forceUpdate: Boolean = false,
    val accentPreset: String = "VIOLET_CYAN",
    val whatsapp: String = "",
    val whatsappEnabled: Boolean = true,
    val telegram: String = "",
    val telegramEnabled: Boolean = true,
    val supportEmail: String = "",
    val supportEmailEnabled: Boolean = true,
    val supportPhone: String = "",
    val supportPhoneEnabled: Boolean = false,
    val websiteUrl: String = "",
    val websiteEnabled: Boolean = false,
    val supportMessage: String = "Reach our engineering desk for custom quotes, timelines, or urgent project support.",
    val privacyPolicy: String = "Your account, orders, project requirements, and attachments are protected with Firebase Authentication and strict per-user Firestore Security Rules. Data is never shared with other customers.",
    val termsText: String = "All orders enter review after submission. Confirmed projects follow the agreed timeline shown inside the order tracker. Number-based integrations strictly support lawful, consent-based, authorized APIs only.",
    val admobBannerId: String = "",
    val admobEnabled: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
