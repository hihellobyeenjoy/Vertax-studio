package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppConfig
import com.example.data.AppNotification
import com.example.data.CatalogSeedData
import com.example.data.MarketplaceRepository
import com.example.data.OrderMessage
import com.example.data.OrderStatus
import com.example.data.PromoBanner
import com.example.data.ServiceItem
import com.example.data.ServiceOrder
import com.example.data.UserProfile
import com.example.data.friendlyFirestoreMessage
import com.example.util.SoundEffects
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class FeedbackBanner(
    val message: String,
    val isError: Boolean = false
)

class MarketplaceViewModel(
    val repository: MarketplaceRepository,
    val currentUserId: String,
    private val userEmail: String,
    private val userEmailVerified: Boolean,
    private val userDisplayName: String,
    private val userPhotoUrl: String,
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(
        userEmailVerified && userEmail.equals(MarketplaceRepository.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
    )
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _adminModeActive = MutableStateFlow(false)
    val adminModeActive: StateFlow<Boolean> = _adminModeActive.asStateFlow()

    private val _localDarkOverride = MutableStateFlow<Boolean?>(null)
    val localDarkOverride: StateFlow<Boolean?> = _localDarkOverride.asStateFlow()

    private val _feedback = MutableStateFlow<FeedbackBanner?>(null)
    val feedback: StateFlow<FeedbackBanner?> = _feedback.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val seenNotificationIds = mutableSetOf<String>()
    private var initialNotifLoadDone = false

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiState("Failed to load profile")

    val appConfigState: StateFlow<UiState<AppConfig>> =
        repository.observeAppConfig(currentUserId).toUiState("Failed to load settings")

    val servicesState: StateFlow<UiState<List<ServiceItem>>> =
        repository.observeServices(currentUserId).toUiState("Failed to load services")

    val bannersState: StateFlow<UiState<List<PromoBanner>>> =
        repository.observeBanners(currentUserId).toUiState("Failed to load banners")

    val customerOrdersState: StateFlow<UiState<List<ServiceOrder>>> =
        repository.observeCustomerOrders(currentUserId).toUiState("Failed to load orders")

    val customerNotificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeCustomerNotifications(currentUserId)
            .onEach { list -> triggerSoundForNewNotifications(list) }
            .toUiState("Failed to load notifications")

    // Admin streams (collected only when Admin panel is rendered and role verified)
    val adminOrdersState: StateFlow<UiState<List<ServiceOrder>>> by lazy {
        repository.observeAllOrders(currentUserId).toUiState("Failed to load admin orders")
    }

    val adminUsersState: StateFlow<UiState<List<UserProfile>>> by lazy {
        repository.observeAllUsers(currentUserId).toUiState("Failed to load users")
    }

    val adminNotificationsState: StateFlow<UiState<List<AppNotification>>> by lazy {
        repository.observeAllNotifications(currentUserId).toUiState("Failed to load notification log")
    }

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(userDisplayName, userEmail, userPhotoUrl)
            val verifiedAdmin = repository.checkIsAdmin(currentUserId, userEmail, userEmailVerified)
            _isAdmin.value = verifiedAdmin
            if (verifiedAdmin) {
                repository.seedCatalogIfEmpty()
            }
        }
    }

    private fun <T> Flow<T>.toUiState(fallbackError: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val ffe = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (ffe == null && error is CancellationException) throw error
                val root = ffe ?: error
                Log.w("MarketplaceVM", fallbackError, root)
                emit(UiState.Error(friendlyFirestoreMessage(root, fallbackError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private fun triggerSoundForNewNotifications(list: List<AppNotification>) {
        if (!initialNotifLoadDone) {
            seenNotificationIds.addAll(list.map { it.id })
            initialNotifLoadDone = true
            return
        }
        val newestUnread = list.firstOrNull { !it.read && it.id !in seenNotificationIds }
        seenNotificationIds.addAll(list.map { it.id })
        if (newestUnread != null) {
            val soundEnabled = (profileState.value as? UiState.Success)?.data?.soundAlerts ?: true
            SoundEffects.play(newestUnread.soundKey, soundEnabled)
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    fun setAdminMode(active: Boolean) {
        if (_isAdmin.value) {
            _adminModeActive.value = active
        }
    }

    fun toggleTheme(dark: Boolean) {
        _localDarkOverride.value = dark
        viewModelScope.launch {
            repository.updatePreferences(darkTheme = dark)
        }
    }

    fun toggleSoundAlerts(enabled: Boolean) {
        viewModelScope.launch {
            val res = repository.updatePreferences(soundAlerts = enabled)
            if (res.isSuccess && enabled) {
                SoundEffects.play("order_confirmed", true)
            }
        }
    }

    fun observeMessages(order: ServiceOrder, isAdminView: Boolean): Flow<List<OrderMessage>> =
        repository.observeOrderMessages(order.id, order.userId, isAdminView, currentUserId)
            .catch { error ->
                val ffe = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (ffe == null && error is CancellationException) throw error
                emit(emptyList())
            }

    fun updateProfile(
        displayName: String,
        phoneNumber: String,
        countryCode: String,
        email: String,
        soundAlerts: Boolean,
        darkTheme: Boolean,
        onDone: () -> Unit = {}
    ) {
        runMutation("Profile updated") {
            repository.updateProfile(displayName, phoneNumber, countryCode, email, soundAlerts, darkTheme)
                .also { if (it.isSuccess) onDone() }
        }
    }

    fun placeOrder(
        service: ServiceItem,
        title: String,
        requirements: String,
        instructions: String,
        referenceLinks: List<String>,
        attachments: List<String>,
        onSuccess: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val profile = (profileState.value as? UiState.Success)?.data
            val result = repository.placeOrder(
                profile = profile,
                service = service,
                title = title,
                requirements = requirements,
                instructions = instructions,
                referenceLinks = referenceLinks,
                attachments = attachments
            )
            _isBusy.value = false
            result.onSuccess { code ->
                SoundEffects.play("new_order", profile?.soundAlerts ?: true)
                onSuccess(code)
            }.onFailure { err ->
                _feedback.value = FeedbackBanner(
                    err.message?.takeIf { it.isNotBlank() && !it.contains("PERMISSION_DENIED") }
                        ?: friendlyFirestoreMessage(err, "Unable to place order."),
                    isError = true
                )
            }
        }
    }

    fun requestCancelOrder(order: ServiceOrder) {
        runMutation("Cancellation request sent") {
            repository.requestOrderCancellation(order)
        }
    }

    fun submitFeedback(orderId: String, rating: Int, feedbackText: String) {
        runMutation("Thank you for your feedback!") {
            repository.submitOrderFeedback(orderId, rating, feedbackText)
        }
    }

    fun sendOrderMessage(
        order: ServiceOrder,
        text: String,
        isAdminView: Boolean,
        attachmentName: String = "",
        attachmentMeta: String = ""
    ) {
        val profile = (profileState.value as? UiState.Success)?.data
        val senderName = if (isAdminView) "Admin Desk" else profile?.displayName?.ifBlank { userDisplayName } ?: "Customer"
        viewModelScope.launch {
            val res = repository.sendOrderMessage(order, senderName, isAdminView, text, attachmentName, attachmentMeta)
            res.onSuccess {
                SoundEffects.play("support_message", profile?.soundAlerts ?: true)
            }.onFailure { err ->
                _feedback.value = FeedbackBanner(friendlyFirestoreMessage(err, "Could not send message."), isError = true)
            }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun deleteNotification(id: String) {
        viewModelScope.launch { repository.deleteNotification(id) }
    }

    // --- ADMIN ACTIONS ---
    fun bootstrapCatalog() {
        runMutation("Default 12 services & banners loaded") {
            repository.seedCatalogIfEmpty()
        }
    }

    fun adminUpdateOrderStatus(
        order: ServiceOrder,
        status: OrderStatus,
        expectedDelivery: String = order.expectedDelivery,
        adminMessage: String = "",
        rejectionReason: String = "",
        onDone: () -> Unit = {}
    ) {
        runMutation("Order updated to ${status.label}") {
            repository.updateOrderStatus(order, status, expectedDelivery, adminMessage, rejectionReason)
                .also { if (it.isSuccess) onDone() }
        }
    }

    fun adminSaveNote(orderId: String, note: String) {
        runMutation("Internal note saved") {
            repository.saveAdminOrderNote(orderId, note)
        }
    }

    fun adminUpsertService(service: ServiceItem, onDone: () -> Unit = {}) {
        runMutation(if (service.id.isBlank()) "Service created" else "Service updated") {
            repository.upsertService(service).also { if (it.isSuccess) onDone() }
        }
    }

    fun adminToggleService(serviceId: String, active: Boolean) {
        runMutation(if (active) "Service activated" else "Service hidden") {
            repository.toggleServiceActive(serviceId, active)
        }
    }

    fun adminDeleteService(serviceId: String) {
        runMutation("Service deleted") {
            repository.deleteService(serviceId)
        }
    }

    fun adminUpsertBanner(banner: PromoBanner, onDone: () -> Unit = {}) {
        runMutation(if (banner.id.isBlank()) "Banner created" else "Banner updated") {
            repository.upsertBanner(banner).also { if (it.isSuccess) onDone() }
        }
    }

    fun adminToggleBanner(bannerId: String, active: Boolean) {
        runMutation(if (active) "Banner active" else "Banner paused") {
            repository.toggleBannerActive(bannerId, active)
        }
    }

    fun adminDeleteBanner(bannerId: String) {
        runMutation("Banner deleted") {
            repository.deleteBanner(bannerId)
        }
    }

    fun adminSendNotification(
        recipients: List<String>,
        title: String,
        body: String,
        type: String = "BROADCAST",
        soundKey: String = "default",
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.sendNotificationToRecipients(recipients, title, body, type, soundKey)
            _isBusy.value = false
            res.onSuccess { count ->
                _feedback.value = FeedbackBanner("Notification sent to $count target(s)")
                onDone()
            }.onFailure { err ->
                _feedback.value = FeedbackBanner(friendlyFirestoreMessage(err, "Failed to send notification."), isError = true)
            }
        }
    }

    fun adminSetUserStatus(userId: String, disabled: Boolean) {
        runMutation(if (disabled) "Account disabled" else "Account restored") {
            repository.updateUserAccountStatus(userId, if (disabled) "DISABLED" else "ACTIVE")
        }
    }

    fun adminSaveAppConfig(config: AppConfig, onDone: () -> Unit = {}) {
        runMutation("App settings published live") {
            repository.saveAppConfig(config).also { if (it.isSuccess) onDone() }
        }
    }

    private fun runMutation(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = block()
            _isBusy.value = false
            res.onSuccess {
                _feedback.value = FeedbackBanner(successMessage, isError = false)
            }.onFailure { err ->
                _feedback.value = FeedbackBanner(
                    err.message?.takeIf { it.isNotBlank() && !it.contains("PERMISSION_DENIED") }
                        ?: friendlyFirestoreMessage(err, "Operation failed."),
                    isError = true
                )
            }
        }
    }

    fun effectiveServices(state: UiState<List<ServiceItem>>): List<ServiceItem> {
        val loaded = (state as? UiState.Success)?.data.orEmpty()
        return loaded.ifEmpty {
            // Read-only catalog preview before admin first seeds Firestore
            CatalogSeedData.initialServices.map {
                ServiceItem(
                    id = it.id,
                    name = it.name,
                    category = it.category,
                    description = it.description,
                    features = it.features,
                    requirements = it.requirements,
                    priceLabel = it.priceLabel,
                    deliveryTime = it.deliveryTime,
                    iconKey = it.iconKey,
                    accentHex = it.accentHex,
                    active = true,
                    featured = it.featured,
                    sortOrder = it.sortOrder
                )
            }
        }
    }

    fun effectiveBanners(state: UiState<List<PromoBanner>>): List<PromoBanner> {
        val loaded = (state as? UiState.Success)?.data.orEmpty()
        return loaded.ifEmpty {
            CatalogSeedData.initialBanners.map {
                PromoBanner(
                    id = it.id,
                    title = it.title,
                    subtitle = it.subtitle,
                    badge = it.badge,
                    imageKey = it.imageKey,
                    actionUrl = it.actionUrl,
                    active = true,
                    sortOrder = it.sortOrder
                )
            }
        }
    }
}
