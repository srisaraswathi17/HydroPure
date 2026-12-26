package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ADMIN_EMAIL
import com.example.data.AquaRepository
import com.example.data.CartItem
import com.example.data.CatalogProduct
import com.example.data.OrderRecord
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.PurifierUnit
import com.example.data.ServiceBooking
import com.example.data.ServiceStatus
import com.example.data.ServiceType
import com.example.data.UserProfile
import com.example.data.WaterLog
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class AquaViewModel(
    private val repository: AquaRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    private val isEmailVerified: Boolean
) : ViewModel() {

    val isAdminAccount: Boolean = isEmailVerified && currentUserEmail == ADMIN_EMAIL

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile(currentUserId).asUiState("profile")

    val purifiersState: StateFlow<UiState<List<PurifierUnit>>> =
        repository.observePurifiers(currentUserId).asUiState("purifiers")

    val waterLogsState: StateFlow<UiState<List<WaterLog>>> =
        repository.observeWaterLogs(currentUserId).asUiState("water logs")

    val cartState: StateFlow<UiState<List<CartItem>>> =
        repository.observeCart(currentUserId).asUiState("cart")

    val myOrdersState: StateFlow<UiState<List<OrderRecord>>> =
        repository.observeMyOrders(currentUserId).asUiState("orders")

    val myBookingsState: StateFlow<UiState<List<ServiceBooking>>> =
        repository.observeMyBookings(currentUserId).asUiState("service bookings")

    val adminUsersState: StateFlow<UiState<List<UserProfile>>> =
        if (isAdminAccount) repository.observeAllUsersAdmin().asUiState("all users")
        else MutableStateFlow(UiState.Success(emptyList()))

    val adminOrdersState: StateFlow<UiState<List<OrderRecord>>> =
        if (isAdminAccount) repository.observeAllOrdersAdmin().asUiState("all orders")
        else MutableStateFlow(UiState.Success(emptyList()))

    val adminBookingsState: StateFlow<UiState<List<ServiceBooking>>> =
        if (isAdminAccount) repository.observeAllBookingsAdmin().asUiState("all bookings")
        else MutableStateFlow(UiState.Success(emptyList()))

    init {
        viewModelScope.launch {
            repository.ensureUserInitialized()
                .onFailure { err ->
                    _toastMessage.value = err.message ?: "Unable to initialize account data."
                }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun todayKey(): String = repository.todayKey()

    fun logWaterIntake(amountMl: Long, purifier: PurifierUnit?, onSuccess: () -> Unit = {}) {
        runAction("Added ${amountMl} mL intake") {
            repository.logWaterIntake(amountMl, purifier).also { if (it.isSuccess) onSuccess() }
        }
    }

    fun updatePurifierReading(
        purifierId: String,
        modelName: String,
        locationLabel: String,
        tdsIn: Long,
        tdsOut: Long,
        phLevel: Double,
        tankLevelPct: Long,
        onAlertCheck: (Long) -> Unit = {}
    ) {
        runAction("Water quality reading saved") {
            repository.updatePurifierReading(
                purifierId, modelName, locationLabel, tdsIn, tdsOut, phLevel, tankLevelPct
            ).also { if (it.isSuccess) onAlertCheck(tdsOut) }
        }
    }

    fun resetFilterStage(purifierId: String, fieldKey: String, label: String) {
        runAction("$label filter reset to 100%") {
            repository.updateFilterStage(purifierId, fieldKey, 100L)
        }
    }

    fun simulateFilterWear(purifier: PurifierUnit) {
        runAction("Updated filter health estimates") {
            repository.updateFilterStage(purifier.id, "sedimentPct", (purifier.sedimentPct - 8L).coerceAtLeast(5L))
        }
    }

    fun addToCart(product: CatalogProduct, quantity: Long, useDealerPricing: Boolean) {
        val tag = if (useDealerPricing) "wholesale" else "cart"
        runAction("Added ${product.name} (x$quantity) to $tag") {
            repository.addToCart(product, quantity, useDealerPricing)
        }
    }

    fun updateCartQty(cartItemId: String, qty: Long) {
        viewModelScope.launch {
            repository.updateCartQty(cartItemId, qty)
                .onFailure { _toastMessage.value = it.message ?: "Failed to update cart." }
        }
    }

    fun removeFromCart(cartItemId: String) {
        runAction("Removed item from cart") { repository.removeFromCart(cartItemId) }
    }

    fun placeOrder(
        profile: UserProfile,
        items: List<CartItem>,
        address: String,
        paymentMethod: PaymentMethod,
        isDealerOrder: Boolean,
        onSuccess: (String) -> Unit
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.placeOrder(profile, items, address, paymentMethod, isDealerOrder)
                .onSuccess { id ->
                    _toastMessage.value = "Order placed successfully (#${id.take(6).uppercase()})"
                    onSuccess(id)
                }
                .onFailure { err ->
                    _toastMessage.value = err.message ?: "Order failed."
                }
            _isSubmitting.value = false
        }
    }

    fun cancelOrder(orderId: String) {
        runAction("Order cancelled") { repository.cancelOwnOrder(orderId) }
    }

    fun bookService(
        customerName: String,
        phone: String,
        address: String,
        serviceType: ServiceType,
        purifierModel: String,
        preferredDate: String,
        preferredSlot: String,
        notes: String,
        onSuccess: () -> Unit
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            repository.createServiceBooking(
                customerName, phone, address, serviceType, purifierModel, preferredDate, preferredSlot, notes
            ).onSuccess {
                _toastMessage.value = "${serviceType.label} scheduled for $preferredDate"
                onSuccess()
            }.onFailure { err ->
                _toastMessage.value = err.message ?: "Failed to book service."
            }
            _isSubmitting.value = false
        }
    }

    fun cancelBooking(bookingId: String) {
        runAction("Service booking cancelled") { repository.cancelOwnBooking(bookingId) }
    }

    fun updateProfile(displayName: String, phone: String, address: String, dailyGoalMl: Long) {
        runAction("Profile updated") {
            repository.updateProfile(displayName, phone, address, dailyGoalMl)
        }
    }

    fun applyForDealer(businessName: String, gstNumber: String, phone: String) {
        runAction("Dealer application submitted for review") {
            repository.applyForDealer(businessName, gstNumber, phone)
        }
    }

    fun adminSetDealerStatus(userId: String, approve: Boolean) {
        val msg = if (approve) "Dealer approved with wholesale pricing" else "Dealer application rejected"
        runAction(msg) { repository.adminUpdateDealerStatus(userId, approve) }
    }

    fun adminSetOrderStatus(orderId: String, status: OrderStatus) {
        runAction("Order marked ${status.label}") { repository.adminUpdateOrderStatus(orderId, status) }
    }

    fun adminSetBookingStatus(bookingId: String, status: ServiceStatus, note: String) {
        runAction("Ticket marked ${status.label}") {
            repository.adminUpdateBookingStatus(bookingId, status, note)
        }
    }

    private fun runAction(successMessage: String, block: suspend () -> Result<Unit>) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            block()
                .onSuccess { _toastMessage.value = successMessage }
                .onFailure { err -> _toastMessage.value = err.message ?: "Something went wrong." }
            _isSubmitting.value = false
        }
    }

    private fun <T> Flow<T>.asUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $label."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    companion object {
        private const val TAG = "AquaVM"

        fun fromUser(repository: AquaRepository, user: FirebaseUser): AquaViewModel =
            AquaViewModel(
                repository = repository,
                currentUserId = user.uid,
                currentUserEmail = user.email ?: "",
                isEmailVerified = user.isEmailVerified
            )
    }
}
