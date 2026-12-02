package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

val PHARMACY_CATEGORIES: List<String> = listOf(
    "Tablets",
    "Capsules",
    "Syrups",
    "Injections",
    "Antibiotics",
    "Pain Relief",
    "Vitamins & Supplements",
    "Creams & Ointments",
    "Baby Care",
    "Personal Care",
    "Medical Equipment",
    "Healthcare Products"
)

val COMPLAINT_CATEGORIES: List<String> = listOf(
    "Delivery Delay",
    "Wrong / Missing Medicine",
    "Packaging Issue",
    "Payment / Refund",
    "Prescription Verification",
    "App / Store Feedback"
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class OfferType(val label: String) {
    TODAY_SPECIAL("Today's Special"),
    WEEKLY_DEAL("Weekly Deal"),
    FESTIVAL("Festival Offer"),
    HEALTHCARE("Healthcare Discount"),
    COMBO("Combo Offer"),
    LIMITED_TIME("Limited Time Deal");

    companion object {
        fun fromRaw(raw: String): OfferType =
            entries.firstOrNull { it.name == raw } ?: TODAY_SPECIAL
    }
}

enum class OrderStatus(val label: String) {
    PLACED("Order Placed"),
    PHARMACIST_VERIFYING("Pharmacist Verifying"),
    CONFIRMED("Confirmed"),
    PACKED("Packed & Ready"),
    OUT_FOR_DELIVERY("Out for Delivery"),
    DELIVERED("Delivered"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PLACED
    }
}

enum class PaymentMethod(val label: String) {
    COD("Cash on Delivery"),
    UPI("UPI (GPay / PhonePe / Paytm)"),
    CARD("Credit / Debit Card"),
    NET_BANKING("Net Banking");

    companion object {
        fun fromRaw(raw: String): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: UPI
    }
}

enum class ComplaintStatus(val label: String) {
    PENDING("Pending"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved");

    companion object {
        fun fromRaw(raw: String): ComplaintStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class PrescriptionStatus(val label: String) {
    PENDING_VERIFICATION("Pending Verification"),
    VERIFIED("Pharmacist Verified"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String): PrescriptionStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING_VERIFICATION
    }
}

@Keep
@IgnoreExtraProperties
data class Medicine(
    @DocumentId val id: String = "",
    val name: String = "",
    val brandName: String = "",
    val manufacturer: String = "",
    val composition: String = "",
    val description: String? = null,
    val category: String = "Tablets",
    val strength: String = "",
    val packSize: String = "",
    val mrp: Double = 0.0,
    val sellingPrice: Double = 0.0,
    val discountPercent: Long = 0L,
    val stockQuantity: Long = 0L,
    val prescriptionRequired: Boolean = false,
    val featured: Boolean = false,
    val popular: Boolean = false,
    val bestSeller: Boolean = false,
    val recentlyAdded: Boolean = false,
    val imageData: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Offer(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val offerType: String = OfferType.TODAY_SPECIAL.name,
    val discountLabel: String = "",
    val couponCode: String? = null,
    val validUntilText: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Coupon(
    @DocumentId val id: String = "",
    val code: String = "",
    val description: String = "",
    val discountPercent: Long = 10L,
    val maxDiscountAmount: Double = 100.0,
    val minOrderAmount: Double = 199.0,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PromoBanner(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val badgeText: String = "",
    val ctaText: String = "Shop Now",
    val imageData: String = "res:img_banner_wellness",
    val active: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String? = null,
    val email: String = "",
    val defaultAddress: String? = null,
    val savedAddresses: List<String> = emptyList(),
    val wishlistIds: List<String> = emptyList(),
    val accountStatus: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val medicineId: String = "",
    val medicineName: String = "",
    val brandName: String = "",
    val strength: String = "",
    val packSize: String = "",
    val mrp: Double = 0.0,
    val sellingPrice: Double = 0.0,
    val quantity: Long = 1L,
    val prescriptionRequired: Boolean = false,
    val imageData: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Prescription(
    @DocumentId val id: String = "",
    val userId: String = "",
    val patientName: String = "",
    val doctorName: String? = null,
    val notes: String? = null,
    val imageData: String = "",
    val status: String = PrescriptionStatus.PENDING_VERIFICATION.name,
    val pharmacistNotes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderItem(
    val medicineId: String = "",
    val name: String = "",
    val quantity: Long = 1L,
    val unitPrice: Double = 0.0,
    val prescriptionRequired: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val items: List<OrderItem> = emptyList(),
    val subtotal: Double = 0.0,
    val discountAmount: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val totalAmount: Double = 0.0,
    val couponCode: String? = null,
    val paymentMethod: String = PaymentMethod.UPI.name,
    val paymentStatus: String = "PENDING",
    val orderStatus: String = OrderStatus.PLACED.name,
    val hasRxItems: Boolean = false,
    val prescriptionId: String? = null,
    val prescriptionVerified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Complaint(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val mobileNumber: String = "",
    val orderId: String? = null,
    val category: String = "Delivery Delay",
    val description: String = "",
    val suggestion: String? = null,
    val rating: Long = 5L,
    val imageData: String? = null,
    val status: String = ComplaintStatus.PENDING.name,
    val adminResponse: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerPhone: String? = null,
    val lastMessage: String = "",
    val unreadByAdmin: Long = 0L,
    val unreadByUser: Long = 0L,
    val supportOnline: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val chatUserId: String = "",
    val senderId: String = "",
    val senderRole: String = "customer",
    val senderName: String = "",
    val text: String = "",
    val messageType: String = "TEXT",
    val imageData: String? = null,
    val orderId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val targetUserId: String = "ALL",
    val title: String = "",
    val message: String = "",
    val type: String = "GENERAL",
    @ServerTimestamp val createdAt: Timestamp? = null
)
