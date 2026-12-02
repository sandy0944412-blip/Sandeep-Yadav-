package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AppNotification
import com.example.data.model.CartItem
import com.example.data.model.ChatMessage
import com.example.data.model.ChatThread
import com.example.data.model.Complaint
import com.example.data.model.Medicine
import com.example.data.model.Order
import com.example.data.model.OrderItem
import com.example.data.model.OrderStatus
import com.example.data.model.Prescription
import com.example.data.model.PrescriptionStatus
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CustomerRepository(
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

    suspend fun checkIsAdmin(userId: String, email: String?, isEmailVerified: Boolean): Boolean {
        if (isEmailVerified && email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)) {
            return true
        }
        return try {
            val snap = db.collection("admins").document(userId).get().await()
            snap.exists()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun ensureUserProfile(userId: String, displayName: String?, email: String?): Result<Unit> {
        val docRef = db.collection("users").document(userId)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val cleanName = (displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "Valued Customer").take(80)
                val cleanEmail = (email?.trim() ?: "").take(120)
                val payload = mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "email" to cleanEmail,
                    "defaultAddress" to "Manas Vihar Market, Indira Nagar, Lucknow",
                    "savedAddresses" to listOf("Manas Vihar Market, Indira Nagar, Lucknow"),
                    "wishlistIds" to emptyList<String>(),
                    "accountStatus" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateProfile(
        userId: String,
        name: String,
        phone: String,
        defaultAddress: String,
        savedAddresses: List<String>
    ): Result<Unit> {
        val docRef = db.collection("users").document(userId)
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user update" }
            val cleanName = name.trim().ifBlank { "Customer" }.take(80)
            val updates = mutableMapOf<String, Any>(
                "name" to cleanName,
                "savedAddresses" to savedAddresses.map { it.trim().take(250) }.filter { it.isNotEmpty() }.take(10),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (phone.trim().isNotEmpty()) updates["phone"] = phone.trim().take(20)
            if (defaultAddress.trim().isNotEmpty()) updates["defaultAddress"] = defaultAddress.trim().take(300)
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleWishlist(userId: String, currentWishlist: List<String>, medicineId: String): Result<Unit> {
        val docRef = db.collection("users").document(userId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val updated = if (medicineId in currentWishlist) {
                currentWishlist.filterNot { it == medicineId }
            } else {
                (currentWishlist + medicineId).distinct().take(50)
            }
            docRef.update(
                mapOf(
                    "wishlistIds" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- CART ---
    fun observeCart(userId: String): Flow<List<CartItem>> = flow {
        val uid = requireUserId()
        val path = "users/$userId/cart"
        emitAll(
            db.collection("users").document(userId).collection("cart")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CartItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addToCart(userId: String, medicine: Medicine, currentQty: Long): Result<Unit> {
        val docRef = db.collection("users").document(userId).collection("cart").document(medicine.id)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(medicine.stockQuantity > 0L) { "Item is currently out of stock" }
            val nextQty = (currentQty + 1L).coerceIn(1L, minOf(99L, medicine.stockQuantity))
            if (currentQty > 0L) {
                docRef.update(
                    mapOf(
                        "quantity" to nextQty,
                        "sellingPrice" to medicine.sellingPrice,
                        "mrp" to medicine.mrp,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "medicineId" to medicine.id,
                    "medicineName" to medicine.name.take(120),
                    "brandName" to medicine.brandName.ifBlank { "Manas Vihar" }.take(80),
                    "strength" to medicine.strength.ifBlank { "Standard" }.take(40),
                    "packSize" to medicine.packSize.ifBlank { "1 Unit" }.take(40),
                    "mrp" to medicine.mrp,
                    "sellingPrice" to medicine.sellingPrice,
                    "quantity" to 1L,
                    "prescriptionRequired" to medicine.prescriptionRequired,
                    "imageData" to medicine.imageData?.takeIf { it.isNotBlank() }?.take(300000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateCartQuantity(userId: String, medicineId: String, newQty: Long): Result<Unit> {
        val docRef = db.collection("users").document(userId).collection("cart").document(medicineId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            if (newQty <= 0L) {
                docRef.delete().await()
            } else {
                docRef.update(
                    mapOf(
                        "quantity" to newQty.coerceIn(1L, 99L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- PRESCRIPTIONS ---
    fun observeUserPrescriptions(userId: String): Flow<List<Prescription>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("prescriptions")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Prescription::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.LIST, "prescriptions")
                    }
                    throw error
                }
        )
    }

    suspend fun uploadPrescription(
        userId: String,
        patientName: String,
        doctorName: String,
        notes: String,
        imageData: String
    ): Result<String> {
        val docRef = db.collection("prescriptions").document()
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(patientName.trim().length >= 2) { "Patient name must be at least 2 characters" }
            require(imageData.length >= 5) { "Please attach a valid prescription image" }
            val payload = mapOf(
                "userId" to uid,
                "patientName" to patientName.trim().take(80),
                "doctorName" to doctorName.trim().takeIf { it.isNotEmpty() }?.take(80),
                "notes" to notes.trim().takeIf { it.isNotEmpty() }?.take(400),
                "imageData" to imageData.take(300000),
                "status" to PrescriptionStatus.PENDING_VERIFICATION.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- ORDERS ---
    fun observeUserOrders(userId: String): Flow<List<Order>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("orders")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.LIST, "orders")
                    }
                    throw error
                }
        )
    }

    suspend fun placeOrder(
        userId: String,
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        cartItems: List<CartItem>,
        subtotal: Double,
        discountAmount: Double,
        deliveryFee: Double,
        totalAmount: Double,
        couponCode: String?,
        paymentMethod: String,
        prescriptionId: String?
    ): Result<String> {
        val orderRef = db.collection("orders").document()
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(cartItems.isNotEmpty()) { "Cart is empty" }
            require(customerName.trim().length >= 2) { "Customer name required" }
            require(customerPhone.trim().length >= 7) { "Valid mobile number required" }
            require(deliveryAddress.trim().length >= 5) { "Delivery address required" }
            val hasRx = cartItems.any { it.prescriptionRequired }
            if (hasRx) {
                require(!prescriptionId.isNullOrBlank()) {
                    "Prescription verification is mandatory for Rx medicines"
                }
            }

            val itemsList = cartItems.take(30).map { item ->
                mapOf(
                    "medicineId" to item.medicineId,
                    "name" to item.medicineName,
                    "quantity" to item.quantity,
                    "unitPrice" to item.sellingPrice,
                    "prescriptionRequired" to item.prescriptionRequired
                )
            }
            val paymentStatus = if (paymentMethod == "COD") "PENDING" else "PAID"
            val payload = mapOf(
                "userId" to uid,
                "customerName" to customerName.trim().take(80),
                "customerPhone" to customerPhone.trim().take(20),
                "deliveryAddress" to deliveryAddress.trim().take(300),
                "items" to itemsList,
                "subtotal" to subtotal,
                "discountAmount" to discountAmount.coerceAtLeast(0.0),
                "deliveryFee" to deliveryFee.coerceAtLeast(0.0),
                "totalAmount" to totalAmount.coerceAtLeast(0.0),
                "couponCode" to couponCode?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }?.take(30),
                "paymentMethod" to paymentMethod,
                "paymentStatus" to paymentStatus,
                "orderStatus" to OrderStatus.PLACED.name,
                "hasRxItems" to hasRx,
                "prescriptionId" to prescriptionId?.takeIf { it.isNotBlank() }?.take(128),
                "prescriptionVerified" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val batch = db.batch()
            batch.set(orderRef, payload)
            cartItems.forEach { item ->
                val cartDoc = db.collection("users").document(uid).collection("cart").document(item.medicineId)
                batch.delete(cartDoc)
            }
            batch.commit().await()
            Result.success(orderRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, orderRef.path)
            Result.failure(e)
        }
    }

    suspend fun cancelOrder(orderId: String): Result<Unit> {
        val docRef = db.collection("orders").document(orderId)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "orderStatus" to OrderStatus.CANCELLED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- COMPLAINTS ---
    fun observeUserComplaints(userId: String): Flow<List<Complaint>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("complaints")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Complaint::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.LIST, "complaints")
                    }
                    throw error
                }
        )
    }

    suspend fun submitComplaint(
        userId: String,
        customerName: String,
        mobileNumber: String,
        orderId: String,
        category: String,
        description: String,
        suggestion: String,
        rating: Long,
        imageData: String?
    ): Result<Unit> {
        val docRef = db.collection("complaints").document()
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(customerName.trim().length >= 2) { "Name must be at least 2 characters" }
            require(mobileNumber.trim().length >= 7) { "Valid mobile number required" }
            require(description.trim().length >= 5) { "Please describe your issue (min 5 characters)" }
            val payload = mapOf(
                "userId" to uid,
                "customerName" to customerName.trim().take(80),
                "mobileNumber" to mobileNumber.trim().take(20),
                "orderId" to orderId.trim().takeIf { it.isNotEmpty() }?.take(60),
                "category" to category.trim().take(60),
                "description" to description.trim().take(1000),
                "suggestion" to suggestion.trim().takeIf { it.isNotEmpty() }?.take(600),
                "rating" to rating.coerceIn(1L, 5L),
                "imageData" to imageData?.takeIf { it.isNotBlank() }?.take(300000),
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- LIVE SUPPORT CHAT ---
    fun observeChatThread(chatUserId: String): Flow<ChatThread?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("chats").document(chatUserId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.GET, "chats/$chatUserId")
                    }
                    throw error
                }
        )
    }

    fun observeChatMessages(chatUserId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("chats").document(chatUserId).collection("messages")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.LIST, "chats/$chatUserId/messages")
                    }
                    throw error
                }
        )
    }

    suspend fun sendChatMessage(
        chatUserId: String,
        senderName: String,
        customerPhone: String?,
        senderRole: String,
        text: String,
        messageType: String = "TEXT",
        imageData: String? = null,
        orderId: String? = null
    ): Result<Unit> {
        val threadRef = db.collection("chats").document(chatUserId)
        val msgRef = threadRef.collection("messages").document()
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().ifBlank {
                when (messageType) {
                    "IMAGE" -> "Shared a medicine photo"
                    "PRESCRIPTION" -> "Uploaded a prescription for pharmacist review"
                    "ORDER_QUERY" -> "Order inquiry: ${orderId ?: ""}".trim()
                    else -> "Hello Pharmacy Support"
                }
            }.take(1000)

            val threadSnap = threadRef.get().await()
            val batch = db.batch()
            if (!threadSnap.exists()) {
                val newThread = mapOf(
                    "userId" to chatUserId,
                    "customerName" to senderName.trim().ifBlank { "Customer" }.take(80),
                    "customerPhone" to customerPhone?.trim()?.takeIf { it.isNotEmpty() }?.take(20),
                    "lastMessage" to cleanText.take(300),
                    "unreadByAdmin" to if (senderRole == "customer") 1L else 0L,
                    "unreadByUser" to if (senderRole == "admin") 1L else 0L,
                    "supportOnline" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                batch.set(threadRef, newThread)
            } else {
                val updates = mutableMapOf<String, Any>(
                    "lastMessage" to cleanText.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (senderRole == "customer") {
                    updates["unreadByAdmin"] = FieldValue.increment(1L)
                    updates["customerName"] = senderName.trim().ifBlank { "Customer" }.take(80)
                    customerPhone?.trim()?.takeIf { it.isNotEmpty() }?.let { updates["customerPhone"] = it.take(20) }
                } else {
                    updates["unreadByUser"] = FieldValue.increment(1L)
                    updates["unreadByAdmin"] = 0L
                }
                batch.update(threadRef, updates)
            }

            val msgPayload = mapOf(
                "chatUserId" to chatUserId,
                "senderId" to uid,
                "senderRole" to senderRole,
                "senderName" to senderName.trim().ifBlank { "User" }.take(80),
                "text" to cleanText,
                "messageType" to messageType,
                "imageData" to imageData?.takeIf { it.isNotBlank() }?.take(300000),
                "orderId" to orderId?.trim()?.takeIf { it.isNotEmpty() }?.take(60),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            batch.set(msgRef, msgPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, msgRef.path)
            Result.failure(e)
        }
    }

    // --- NOTIFICATIONS ---
    fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("notifications")
                .whereIn("targetUserId", listOf(userId, "ALL"))
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.LIST, "notifications")
                    }
                    throw error
                }
        )
    }

    // --- ADMIN STREAMS & ACTIONS ---
    fun observeAllOrders(): Flow<List<Order>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("orders")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.LIST, "orders")
                    }
                    throw error
                }
        )
    }

    fun observeAllPrescriptions(): Flow<List<Prescription>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("prescriptions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Prescription::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.LIST, "prescriptions")
                    }
                    throw error
                }
        )
    }

    fun observeAllComplaints(): Flow<List<Complaint>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("complaints")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Complaint::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.LIST, "complaints")
                    }
                    throw error
                }
        )
    }

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.LIST, "users")
                    }
                    throw error
                }
        )
    }

    fun observeAllChatThreads(): Flow<List<ChatThread>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("chats")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.LIST, "chats")
                    }
                    throw error
                }
        )
    }

    suspend fun adminUpdateOrder(
        orderId: String,
        orderStatus: String,
        paymentStatus: String,
        prescriptionVerified: Boolean
    ): Result<Unit> {
        val docRef = db.collection("orders").document(orderId)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "orderStatus" to orderStatus,
                    "paymentStatus" to paymentStatus,
                    "prescriptionVerified" to prescriptionVerified,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminVerifyPrescription(
        prescriptionId: String,
        status: String,
        pharmacistNotes: String
    ): Result<Unit> {
        val docRef = db.collection("prescriptions").document(prescriptionId)
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "status" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (pharmacistNotes.trim().isNotEmpty()) {
                updates["pharmacistNotes"] = pharmacistNotes.trim().take(400)
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateComplaint(
        complaintId: String,
        status: String,
        adminResponse: String
    ): Result<Unit> {
        val docRef = db.collection("complaints").document(complaintId)
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "status" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (adminResponse.trim().isNotEmpty()) {
                updates["adminResponse"] = adminResponse.trim().take(600)
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateUserAccountStatus(userId: String, accountStatus: String): Result<Unit> {
        val docRef = db.collection("users").document(userId)
        return try {
            requireUserId()
            docRef.update(
                mapOf(
                    "accountStatus" to accountStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminSendNotification(
        targetUserId: String,
        title: String,
        message: String,
        type: String
    ): Result<Unit> {
        val docRef = db.collection("notifications").document()
        return try {
            requireUserId()
            require(title.trim().length >= 2) { "Notification title required" }
            require(message.trim().length >= 2) { "Notification message required" }
            docRef.set(
                mapOf(
                    "targetUserId" to targetUserId.trim().ifBlank { "ALL" }.take(128),
                    "title" to title.trim().take(100),
                    "message" to message.trim().take(500),
                    "type" to type,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }
}
