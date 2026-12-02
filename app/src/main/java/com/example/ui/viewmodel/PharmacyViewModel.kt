package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.CatalogRepository
import com.example.data.firebase.CustomerRepository
import com.example.data.firebase.unwrapFirestoreError
import com.example.data.model.AppNotification
import com.example.data.model.CartItem
import com.example.data.model.ChatMessage
import com.example.data.model.ChatThread
import com.example.data.model.Complaint
import com.example.data.model.Coupon
import com.example.data.model.Medicine
import com.example.data.model.Offer
import com.example.data.model.Prescription
import com.example.data.model.PromoBanner
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.Order
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class PharmacyViewModel(
    private val catalogRepo: CatalogRepository,
    private val customerRepo: CustomerRepository,
    val currentUserId: String,
    val currentUserName: String,
    val currentUserEmail: String,
    private val isEmailVerified: Boolean
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _feedback = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val feedback: SharedFlow<String> = _feedback.asSharedFlow()

    private val _appliedCoupon = MutableStateFlow<Coupon?>(null)
    val appliedCoupon: StateFlow<Coupon?> = _appliedCoupon.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>("All")
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    private val _storeSearchQuery = MutableStateFlow("")
    val storeSearchQuery: StateFlow<String> = _storeSearchQuery.asStateFlow()

    val medicinesState: StateFlow<UiState<List<Medicine>>> =
        catalogRepo.observeMedicines().toUiState("medicines")

    val offersState: StateFlow<UiState<List<Offer>>> =
        catalogRepo.observeOffers().toUiState("offers")

    val couponsState: StateFlow<UiState<List<Coupon>>> =
        catalogRepo.observeCoupons().toUiState("coupons")

    val bannersState: StateFlow<UiState<List<PromoBanner>>> =
        catalogRepo.observeBanners().toUiState("banners")

    val userProfile: StateFlow<UserProfile?> =
        customerRepo.observeUserProfile(currentUserId)
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Profile stream error", root)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val cartItems: StateFlow<List<CartItem>> =
        customerRepo.observeCart(currentUserId)
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Cart stream error", root)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val userOrders: StateFlow<List<Order>> =
        customerRepo.observeUserOrders(currentUserId)
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Orders stream error", root)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val userPrescriptions: StateFlow<List<Prescription>> =
        customerRepo.observeUserPrescriptions(currentUserId)
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Prescriptions stream error", root)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val userComplaints: StateFlow<List<Complaint>> =
        customerRepo.observeUserComplaints(currentUserId)
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Complaints stream error", root)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notifications: StateFlow<List<AppNotification>> =
        customerRepo.observeNotifications(currentUserId)
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Notifications stream error", root)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val chatThread: StateFlow<ChatThread?> =
        customerRepo.observeChatThread(currentUserId)
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Chat thread stream error", root)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val chatMessages: StateFlow<List<ChatMessage>> =
        customerRepo.observeChatMessages(currentUserId)
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Chat messages stream error", root)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Admin-gated streams (only attach when isAdmin is true)
    val adminOrders: StateFlow<List<Order>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) customerRepo.observeAllOrders() else flowOf(emptyList())
        }.catch { error ->
            Log.w(TAG, "Admin orders error", unwrapFirestoreError(error))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminPrescriptions: StateFlow<List<Prescription>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) customerRepo.observeAllPrescriptions() else flowOf(emptyList())
        }.catch { error ->
            Log.w(TAG, "Admin Rx error", unwrapFirestoreError(error))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminComplaints: StateFlow<List<Complaint>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) customerRepo.observeAllComplaints() else flowOf(emptyList())
        }.catch { error ->
            Log.w(TAG, "Admin complaints error", unwrapFirestoreError(error))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminUsers: StateFlow<List<UserProfile>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) customerRepo.observeAllUsers() else flowOf(emptyList())
        }.catch { error ->
            Log.w(TAG, "Admin users error", unwrapFirestoreError(error))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminChatThreads: StateFlow<List<ChatThread>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) customerRepo.observeAllChatThreads() else flowOf(emptyList())
        }.catch { error ->
            Log.w(TAG, "Admin chat threads error", unwrapFirestoreError(error))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            customerRepo.ensureUserProfile(currentUserId, currentUserName, currentUserEmail)
            val admin = customerRepo.checkIsAdmin(currentUserId, currentUserEmail, isEmailVerified)
            _isAdmin.value = admin
            if (admin) {
                catalogRepo.seedInitialCatalogIfEmpty()
            }
        }
    }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreError(error)
                Log.w(TAG, "Error observing $label", root)
                emit(UiState.Error(root.message ?: "Failed to load $label"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    fun setSelectedCategory(category: String?) {
        _selectedCategory.value = category
    }

    fun setStoreSearchQuery(query: String) {
        _storeSearchQuery.value = query
    }

    fun emitMessage(message: String) {
        _feedback.tryEmit(message)
    }

    fun addToCart(medicine: Medicine) {
        viewModelScope.launch {
            if (userProfile.value?.accountStatus == "BLOCKED") {
                _feedback.emit("Account is temporarily restricted. Please contact support.")
                return@launch
            }
            val currentQty = cartItems.value.firstOrNull { it.medicineId == medicine.id }?.quantity ?: 0L
            customerRepo.addToCart(currentUserId, medicine, currentQty)
                .onSuccess { _feedback.emit("Added ${medicine.name} to cart") }
                .onFailure { _feedback.emit(it.message ?: "Unable to add to cart") }
        }
    }

    fun updateCartQty(medicineId: String, newQty: Long) {
        viewModelScope.launch {
            customerRepo.updateCartQuantity(currentUserId, medicineId, newQty)
                .onFailure { _feedback.emit(it.message ?: "Could not update quantity") }
        }
    }

    fun applyCouponCode(rawCode: String, subtotal: Double) {
        val code = rawCode.trim().uppercase()
        if (code.isBlank()) {
            _appliedCoupon.value = null
            return
        }
        val coupons = (couponsState.value as? UiState.Success)?.data ?: emptyList()
        val match = coupons.firstOrNull { it.code.equals(code, ignoreCase = true) && it.active }
        if (match == null) {
            _feedback.tryEmit("Coupon '$code' is invalid or expired")
        } else if (subtotal < match.minOrderAmount) {
            _feedback.tryEmit("Add ₹${(match.minOrderAmount - subtotal).toInt()} more to apply ${match.code}")
        } else {
            _appliedCoupon.value = match
            _feedback.tryEmit("Coupon ${match.code} applied!")
        }
    }

    fun clearCoupon() {
        _appliedCoupon.value = null
    }

    fun toggleWishlist(medicineId: String) {
        viewModelScope.launch {
            val current = userProfile.value?.wishlistIds ?: emptyList()
            val added = medicineId !in current
            customerRepo.toggleWishlist(currentUserId, current, medicineId)
                .onSuccess {
                    _feedback.emit(if (added) "Saved to Wishlist" else "Removed from Wishlist")
                }
                .onFailure { _feedback.emit(it.message ?: "Failed to update wishlist") }
        }
    }

    fun updateUserProfile(name: String, phone: String, defaultAddress: String, savedAddresses: List<String>) {
        viewModelScope.launch {
            customerRepo.updateProfile(currentUserId, name, phone, defaultAddress, savedAddresses)
                .onSuccess { _feedback.emit("Profile updated") }
                .onFailure { _feedback.emit(it.message ?: "Failed to update profile") }
        }
    }

    fun uploadPrescription(
        patientName: String,
        doctorName: String,
        notes: String,
        imageData: String,
        onUploaded: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            customerRepo.uploadPrescription(currentUserId, patientName, doctorName, notes, imageData)
                .onSuccess { rxId ->
                    _feedback.emit("Prescription uploaded for pharmacist verification")
                    onUploaded(rxId)
                }
                .onFailure { _feedback.emit(it.message ?: "Prescription upload failed") }
        }
    }

    fun placeOrder(
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        paymentMethod: String,
        prescriptionId: String?,
        onSuccess: (String) -> Unit
    ) {
        viewModelScope.launch {
            if (userProfile.value?.accountStatus == "BLOCKED") {
                _feedback.emit("Account restricted. Contact Manas Vihar Pharmacy support.")
                return@launch
            }
            val items = cartItems.value
            if (items.isEmpty()) {
                _feedback.emit("Your cart is empty")
                return@launch
            }
            val subtotal = items.sumOf { it.sellingPrice * it.quantity }
            val coupon = _appliedCoupon.value
            val discount = if (coupon != null && subtotal >= coupon.minOrderAmount) {
                minOf(subtotal * (coupon.discountPercent / 100.0), coupon.maxDiscountAmount)
            } else 0.0
            val deliveryFee = if (subtotal >= 499.0) 0.0 else 35.0
            val total = (subtotal - discount + deliveryFee).coerceAtLeast(0.0)

            customerRepo.placeOrder(
                userId = currentUserId,
                customerName = customerName,
                customerPhone = customerPhone,
                deliveryAddress = deliveryAddress,
                cartItems = items,
                subtotal = subtotal,
                discountAmount = discount,
                deliveryFee = deliveryFee,
                totalAmount = total,
                couponCode = if (discount > 0) coupon?.code else null,
                paymentMethod = paymentMethod,
                prescriptionId = prescriptionId
            ).onSuccess { orderId ->
                _appliedCoupon.value = null
                _feedback.emit("Order confirmed! Tracking ID: ${orderId.take(8).uppercase()}")
                onSuccess(orderId)
            }.onFailure {
                _feedback.emit(it.message ?: "Order failed. Please verify all fields.")
            }
        }
    }

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            customerRepo.cancelOrder(orderId)
                .onSuccess { _feedback.emit("Order cancelled") }
                .onFailure { _feedback.emit(it.message ?: "Cannot cancel order at this stage") }
        }
    }

    fun submitComplaint(
        customerName: String,
        mobileNumber: String,
        orderId: String,
        category: String,
        description: String,
        suggestion: String,
        rating: Long,
        imageData: String?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            customerRepo.submitComplaint(
                userId = currentUserId,
                customerName = customerName,
                mobileNumber = mobileNumber,
                orderId = orderId,
                category = category,
                description = description,
                suggestion = suggestion,
                rating = rating,
                imageData = imageData
            ).onSuccess {
                _feedback.emit("Complaint & feedback submitted")
                onSuccess()
            }.onFailure {
                _feedback.emit(it.message ?: "Failed to submit complaint")
            }
        }
    }

    fun sendCustomerMessage(
        text: String,
        messageType: String = "TEXT",
        imageData: String? = null,
        orderId: String? = null
    ) {
        viewModelScope.launch {
            val profile = userProfile.value
            val senderName = profile?.name ?: currentUserName.ifBlank { "Customer" }
            customerRepo.sendChatMessage(
                chatUserId = currentUserId,
                senderName = senderName,
                customerPhone = profile?.phone,
                senderRole = "customer",
                text = text,
                messageType = messageType,
                imageData = imageData,
                orderId = orderId
            ).onFailure {
                _feedback.emit(it.message ?: "Failed to send message")
            }
        }
    }

    // --- ADMIN ACTIONS ---
    fun observeThreadMessagesForAdmin(chatUserId: String): Flow<List<ChatMessage>> =
        customerRepo.observeChatMessages(chatUserId)

    fun adminReplyChat(chatUserId: String, text: String) {
        viewModelScope.launch {
            customerRepo.sendChatMessage(
                chatUserId = chatUserId,
                senderName = "Manas Vihar Pharmacist",
                customerPhone = null,
                senderRole = "admin",
                text = text,
                messageType = "TEXT"
            ).onFailure { _feedback.emit(it.message ?: "Reply failed") }
        }
    }

    fun adminSaveMedicine(medicine: Medicine, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            catalogRepo.saveMedicine(medicine)
                .onSuccess {
                    _feedback.emit("Medicine saved")
                    onDone()
                }
                .onFailure { _feedback.emit(it.message ?: "Save failed") }
        }
    }

    fun adminDeleteMedicine(medicineId: String) {
        viewModelScope.launch {
            catalogRepo.deleteMedicine(medicineId)
                .onSuccess { _feedback.emit("Medicine deleted") }
                .onFailure { _feedback.emit(it.message ?: "Delete failed") }
        }
    }

    fun adminSaveOffer(offer: Offer, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            catalogRepo.saveOffer(offer)
                .onSuccess {
                    _feedback.emit("Offer saved")
                    onDone()
                }
                .onFailure { _feedback.emit(it.message ?: "Offer save failed") }
        }
    }

    fun adminDeleteOffer(offerId: String) {
        viewModelScope.launch {
            catalogRepo.deleteOffer(offerId)
                .onSuccess { _feedback.emit("Offer removed") }
                .onFailure { _feedback.emit(it.message ?: "Delete failed") }
        }
    }

    fun adminSaveCoupon(coupon: Coupon, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            catalogRepo.saveCoupon(coupon)
                .onSuccess {
                    _feedback.emit("Coupon saved")
                    onDone()
                }
                .onFailure { _feedback.emit(it.message ?: "Coupon save failed") }
        }
    }

    fun adminDeleteCoupon(couponId: String) {
        viewModelScope.launch {
            catalogRepo.deleteCoupon(couponId)
                .onSuccess { _feedback.emit("Coupon removed") }
                .onFailure { _feedback.emit(it.message ?: "Delete failed") }
        }
    }

    fun adminSaveBanner(banner: PromoBanner, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            catalogRepo.saveBanner(banner)
                .onSuccess {
                    _feedback.emit("Banner updated")
                    onDone()
                }
                .onFailure { _feedback.emit(it.message ?: "Banner save failed") }
        }
    }

    fun adminDeleteBanner(bannerId: String) {
        viewModelScope.launch {
            catalogRepo.deleteBanner(bannerId)
                .onSuccess { _feedback.emit("Banner deleted") }
                .onFailure { _feedback.emit(it.message ?: "Delete failed") }
        }
    }

    fun adminUpdateOrder(orderId: String, orderStatus: String, paymentStatus: String, rxVerified: Boolean) {
        viewModelScope.launch {
            customerRepo.adminUpdateOrder(orderId, orderStatus, paymentStatus, rxVerified)
                .onSuccess { _feedback.emit("Order updated to $orderStatus") }
                .onFailure { _feedback.emit(it.message ?: "Order update failed") }
        }
    }

    fun adminVerifyPrescription(prescriptionId: String, status: String, notes: String) {
        viewModelScope.launch {
            customerRepo.adminVerifyPrescription(prescriptionId, status, notes)
                .onSuccess { _feedback.emit("Prescription marked $status") }
                .onFailure { _feedback.emit(it.message ?: "Verification update failed") }
        }
    }

    fun adminUpdateComplaint(complaintId: String, status: String, response: String) {
        viewModelScope.launch {
            customerRepo.adminUpdateComplaint(complaintId, status, response)
                .onSuccess { _feedback.emit("Complaint updated") }
                .onFailure { _feedback.emit(it.message ?: "Failed to update complaint") }
        }
    }

    fun adminToggleUserStatus(user: UserProfile) {
        viewModelScope.launch {
            val next = if (user.accountStatus == "ACTIVE") "BLOCKED" else "ACTIVE"
            customerRepo.adminUpdateUserAccountStatus(user.userId, next)
                .onSuccess { _feedback.emit("${user.name} marked $next") }
                .onFailure { _feedback.emit(it.message ?: "Failed to update user") }
        }
    }

    fun adminBroadcastNotification(targetUserId: String, title: String, message: String, type: String) {
        viewModelScope.launch {
            customerRepo.adminSendNotification(targetUserId, title, message, type)
                .onSuccess { _feedback.emit("Notification sent") }
                .onFailure { _feedback.emit(it.message ?: "Failed to send notification") }
        }
    }

    fun adminSeedCatalog() {
        viewModelScope.launch {
            catalogRepo.seedInitialCatalogIfEmpty()
                .onSuccess { seeded ->
                    _feedback.emit(if (seeded) "Catalog initialized in Firestore" else "Catalog already populated")
                }
                .onFailure { _feedback.emit(it.message ?: "Catalog seed failed") }
        }
    }

    private companion object {
        const val TAG = "PharmacyVM"
    }
}
