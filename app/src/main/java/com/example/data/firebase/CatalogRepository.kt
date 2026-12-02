package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.CatalogSeedData
import com.example.data.model.Coupon
import com.example.data.model.Medicine
import com.example.data.model.Offer
import com.example.data.model.PromoBanner
import com.google.firebase.Firebase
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

class CatalogRepository(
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

    fun observeMedicines(): Flow<List<Medicine>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("medicines")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Medicine::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.LIST, "medicines")
                    }
                    throw error
                }
        )
    }

    fun observeOffers(): Flow<List<Offer>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("offers")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Offer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.LIST, "offers")
                    }
                    throw error
                }
        )
    }

    fun observeCoupons(): Flow<List<Coupon>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("coupons")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Coupon::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.LIST, "coupons")
                    }
                    throw error
                }
        )
    }

    fun observeBanners(): Flow<List<PromoBanner>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("banners")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PromoBanner::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                }
                .catch { error ->
                    val root = unwrapFirestoreError(error)
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(root, OperationType.LIST, "banners")
                    }
                    throw error
                }
        )
    }

    suspend fun seedInitialCatalogIfEmpty(): Result<Boolean> {
        return try {
            requireUserId()
            val existingMeds = db.collection("medicines").limit(1).get().await()
            if (!existingMeds.isEmpty) {
                return Result.success(false)
            }
            val batch = db.batch()
            CatalogSeedData.defaultMedicines.forEach { med ->
                val ref = db.collection("medicines").document(med.id)
                batch.set(ref, medicineToCreateMap(med))
            }
            CatalogSeedData.defaultOffers.forEach { offer ->
                val ref = db.collection("offers").document(offer.id)
                batch.set(ref, offerToCreateMap(offer))
            }
            CatalogSeedData.defaultCoupons.forEach { coupon ->
                val ref = db.collection("coupons").document(coupon.id)
                batch.set(ref, couponToCreateMap(coupon))
            }
            CatalogSeedData.defaultBanners.forEach { banner ->
                val ref = db.collection("banners").document(banner.id)
                batch.set(ref, bannerToCreateMap(banner))
            }
            batch.commit().await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "medicines")
            Result.failure(e)
        }
    }

    suspend fun saveMedicine(medicine: Medicine): Result<Unit> {
        val isNew = medicine.id.isBlank()
        val docRef = if (isNew) {
            db.collection("medicines").document()
        } else {
            db.collection("medicines").document(medicine.id)
        }
        return try {
            requireUserId()
            require(medicine.name.trim().length >= 2) { "Medicine name must be at least 2 characters" }
            require(medicine.mrp > 0 && medicine.sellingPrice > 0 && medicine.sellingPrice <= medicine.mrp) {
                "Selling price must be positive and not exceed MRP"
            }
            if (isNew) {
                docRef.set(medicineToCreateMap(medicine)).await()
            } else {
                docRef.update(medicineToUpdateMap(medicine)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteMedicine(medicineId: String): Result<Unit> {
        val path = "medicines/$medicineId"
        return try {
            requireUserId()
            require(medicineId.isNotBlank()) { "Medicine ID required" }
            db.collection("medicines").document(medicineId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveOffer(offer: Offer): Result<Unit> {
        val isNew = offer.id.isBlank()
        val docRef = if (isNew) db.collection("offers").document() else db.collection("offers").document(offer.id)
        return try {
            requireUserId()
            require(offer.title.trim().length >= 2) { "Offer title must be at least 2 characters" }
            if (isNew) {
                docRef.set(offerToCreateMap(offer)).await()
            } else {
                docRef.update(offerToUpdateMap(offer)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteOffer(offerId: String): Result<Unit> = try {
        requireUserId()
        db.collection("offers").document(offerId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "offers/$offerId")
        Result.failure(e)
    }

    suspend fun saveCoupon(coupon: Coupon): Result<Unit> {
        val isNew = coupon.id.isBlank()
        val docRef = if (isNew) db.collection("coupons").document() else db.collection("coupons").document(coupon.id)
        return try {
            requireUserId()
            require(coupon.code.trim().length >= 2) { "Coupon code required" }
            if (isNew) {
                docRef.set(couponToCreateMap(coupon)).await()
            } else {
                docRef.update(couponToUpdateMap(coupon)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCoupon(couponId: String): Result<Unit> = try {
        requireUserId()
        db.collection("coupons").document(couponId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "coupons/$couponId")
        Result.failure(e)
    }

    suspend fun saveBanner(banner: PromoBanner): Result<Unit> {
        val isNew = banner.id.isBlank()
        val docRef = if (isNew) db.collection("banners").document() else db.collection("banners").document(banner.id)
        return try {
            requireUserId()
            require(banner.title.trim().length >= 2) { "Banner title required" }
            if (isNew) {
                docRef.set(bannerToCreateMap(banner)).await()
            } else {
                docRef.update(bannerToUpdateMap(banner)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteBanner(bannerId: String): Result<Unit> = try {
        requireUserId()
        db.collection("banners").document(bannerId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "banners/$bannerId")
        Result.failure(e)
    }

    private fun medicineToCreateMap(m: Medicine): Map<String, Any> {
        val discount = if (m.mrp > 0) {
            (((m.mrp - m.sellingPrice) / m.mrp) * 100.0).toLong().coerceIn(0L, 95L)
        } else 0L
        return mapOf(
            "name" to m.name.trim().take(120),
            "brandName" to m.brandName.trim().ifBlank { "Manas Vihar" }.take(80),
            "manufacturer" to m.manufacturer.trim().ifBlank { "Certified Pharma" }.take(100),
            "composition" to m.composition.trim().ifBlank { "Standard Formulation" }.take(200),
            "description" to m.description?.trim()?.takeIf { it.isNotEmpty() }?.take(1000),
            "category" to m.category.trim().take(60),
            "strength" to m.strength.trim().ifBlank { "Standard" }.take(40),
            "packSize" to m.packSize.trim().ifBlank { "1 Unit" }.take(40),
            "mrp" to m.mrp,
            "sellingPrice" to m.sellingPrice.coerceAtMost(m.mrp),
            "discountPercent" to discount,
            "stockQuantity" to m.stockQuantity.coerceAtLeast(0L),
            "prescriptionRequired" to m.prescriptionRequired,
            "featured" to m.featured,
            "popular" to m.popular,
            "bestSeller" to m.bestSeller,
            "recentlyAdded" to m.recentlyAdded,
            "imageData" to m.imageData?.takeIf { it.isNotBlank() }?.take(300000),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>
    }

    private fun medicineToUpdateMap(m: Medicine): Map<String, Any> {
        val discount = if (m.mrp > 0) {
            (((m.mrp - m.sellingPrice) / m.mrp) * 100.0).toLong().coerceIn(0L, 95L)
        } else 0L
        val map = mutableMapOf<String, Any>(
            "name" to m.name.trim().take(120),
            "brandName" to m.brandName.trim().ifBlank { "Manas Vihar" }.take(80),
            "manufacturer" to m.manufacturer.trim().ifBlank { "Certified Pharma" }.take(100),
            "composition" to m.composition.trim().ifBlank { "Standard Formulation" }.take(200),
            "category" to m.category.trim().take(60),
            "strength" to m.strength.trim().ifBlank { "Standard" }.take(40),
            "packSize" to m.packSize.trim().ifBlank { "1 Unit" }.take(40),
            "mrp" to m.mrp,
            "sellingPrice" to m.sellingPrice.coerceAtMost(m.mrp),
            "discountPercent" to discount,
            "stockQuantity" to m.stockQuantity.coerceAtLeast(0L),
            "prescriptionRequired" to m.prescriptionRequired,
            "featured" to m.featured,
            "popular" to m.popular,
            "bestSeller" to m.bestSeller,
            "recentlyAdded" to m.recentlyAdded,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        m.description?.trim()?.takeIf { it.isNotEmpty() }?.let { map["description"] = it.take(1000) }
        m.imageData?.takeIf { it.isNotBlank() }?.let { map["imageData"] = it.take(300000) }
        return map
    }

    private fun offerToCreateMap(o: Offer): Map<String, Any> = mapOf(
        "title" to o.title.trim().take(100),
        "subtitle" to o.subtitle.trim().ifBlank { "Special Pharmacy Savings" }.take(200),
        "offerType" to OfferTypeFallback(o.offerType),
        "discountLabel" to o.discountLabel.trim().ifBlank { "OFFER" }.take(40),
        "couponCode" to o.couponCode?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }?.take(30),
        "validUntilText" to o.validUntilText.trim().ifBlank { "Limited Time" }.take(60),
        "active" to o.active,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>

    private fun offerToUpdateMap(o: Offer): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "title" to o.title.trim().take(100),
            "subtitle" to o.subtitle.trim().ifBlank { "Special Pharmacy Savings" }.take(200),
            "offerType" to OfferTypeFallback(o.offerType),
            "discountLabel" to o.discountLabel.trim().ifBlank { "OFFER" }.take(40),
            "validUntilText" to o.validUntilText.trim().ifBlank { "Limited Time" }.take(60),
            "active" to o.active,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        o.couponCode?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }?.let { map["couponCode"] = it.take(30) }
        return map
    }

    private fun OfferTypeFallback(raw: String): String {
        val allowed = setOf("TODAY_SPECIAL", "WEEKLY_DEAL", "FESTIVAL", "HEALTHCARE", "COMBO", "LIMITED_TIME")
        return if (raw in allowed) raw else "TODAY_SPECIAL"
    }

    private fun couponToCreateMap(c: Coupon): Map<String, Any> = mapOf(
        "code" to c.code.trim().uppercase().take(30),
        "description" to c.description.trim().ifBlank { "Discount coupon" }.take(160),
        "discountPercent" to c.discountPercent.coerceIn(1L, 90L),
        "maxDiscountAmount" to c.maxDiscountAmount.coerceAtLeast(0.0),
        "minOrderAmount" to c.minOrderAmount.coerceAtLeast(0.0),
        "active" to c.active,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun couponToUpdateMap(c: Coupon): Map<String, Any> = mapOf(
        "code" to c.code.trim().uppercase().take(30),
        "description" to c.description.trim().ifBlank { "Discount coupon" }.take(160),
        "discountPercent" to c.discountPercent.coerceIn(1L, 90L),
        "maxDiscountAmount" to c.maxDiscountAmount.coerceAtLeast(0.0),
        "minOrderAmount" to c.minOrderAmount.coerceAtLeast(0.0),
        "active" to c.active,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun bannerToCreateMap(b: PromoBanner): Map<String, Any> = mapOf(
        "title" to b.title.trim().take(80),
        "subtitle" to b.subtitle.trim().ifBlank { "Manas Vihar Pharmacy" }.take(160),
        "badgeText" to b.badgeText.trim().ifBlank { "OFFER" }.take(30),
        "ctaText" to b.ctaText.trim().ifBlank { "Shop Now" }.take(30),
        "imageData" to b.imageData.ifBlank { "res:img_banner_wellness" }.take(300000),
        "active" to b.active,
        "sortOrder" to b.sortOrder.coerceIn(0L, 100L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun bannerToUpdateMap(b: PromoBanner): Map<String, Any> = mapOf(
        "title" to b.title.trim().take(80),
        "subtitle" to b.subtitle.trim().ifBlank { "Manas Vihar Pharmacy" }.take(160),
        "badgeText" to b.badgeText.trim().ifBlank { "OFFER" }.take(30),
        "ctaText" to b.ctaText.trim().ifBlank { "Shop Now" }.take(30),
        "imageData" to b.imageData.ifBlank { "res:img_banner_wellness" }.take(300000),
        "active" to b.active,
        "sortOrder" to b.sortOrder.coerceIn(0L, 100L),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}
