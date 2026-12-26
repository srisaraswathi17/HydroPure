package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AquaRepository(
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
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email == ADMIN_EMAIL
    }

    fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // --- Observers (auth-gated upstream via key(uid)) ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logAndRethrow(error, OperationType.GET, path, userId) }
        )
    }

    fun observePurifiers(userId: String): Flow<List<PurifierUnit>> = flow {
        val path = "users/$userId/purifiers"
        emitAll(
            db.collection("users").document(userId).collection("purifiers")
                .snapshots()
                .map { snap -> snap.toObjects(PurifierUnit::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logAndRethrow(error, OperationType.LIST, path, userId) }
        )
    }

    fun observeWaterLogs(userId: String): Flow<List<WaterLog>> = flow {
        val path = "users/$userId/water_logs"
        emitAll(
            db.collection("users").document(userId).collection("water_logs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WaterLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateKey }
                }
                .catch { error -> logAndRethrow(error, OperationType.LIST, path, userId) }
        )
    }

    fun observeCart(userId: String): Flow<List<CartItem>> = flow {
        val path = "users/$userId/cart"
        emitAll(
            db.collection("users").document(userId).collection("cart")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CartItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.productName }
                }
                .catch { error -> logAndRethrow(error, OperationType.LIST, path, userId) }
        )
    }

    fun observeMyOrders(userId: String): Flow<List<OrderRecord>> = flow {
        val path = "orders"
        emitAll(
            db.collection("orders")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(OrderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logAndRethrow(error, OperationType.LIST, path, userId) }
        )
    }

    fun observeMyBookings(userId: String): Flow<List<ServiceBooking>> = flow {
        val path = "service_bookings"
        emitAll(
            db.collection("service_bookings")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ServiceBooking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logAndRethrow(error, OperationType.LIST, path, userId) }
        )
    }

    // --- Admin Observers (strictly invoked only when isCurrentUserAdmin()) ---

    fun observeAllUsersAdmin(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dealerStatus == DealerStatus.PENDING.name }
                }
                .catch { error -> logAndRethrow(error, OperationType.LIST, "users", uid) }
        )
    }

    fun observeAllOrdersAdmin(): Flow<List<OrderRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("orders")
                .snapshots()
                .map { snap ->
                    snap.toObjects(OrderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logAndRethrow(error, OperationType.LIST, "orders", uid) }
        )
    }

    fun observeAllBookingsAdmin(): Flow<List<ServiceBooking>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("service_bookings")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ServiceBooking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logAndRethrow(error, OperationType.LIST, "service_bookings", uid) }
        )
    }

    private fun logAndRethrow(error: Throwable, op: OperationType, path: String, expectedUid: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val target = firestoreError ?: (error as? Exception)
        if (target != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(target, op, path)
        }
        throw error
    }

    // --- Bootstrap Account & Initial Purifier Unit ---

    suspend fun ensureUserInitialized(): Result<Unit> = runSafeMutation(OperationType.WRITE, "users") {
        val user = auth.currentUser ?: throw IllegalStateException("Not signed in")
        val uid = user.uid
        val profileRef = db.collection("users").document(uid)
        val snap = profileRef.get().await()
        if (!snap.exists()) {
            val isAdmin = isCurrentUserAdmin()
            val payload = mapOf(
                "userId" to uid,
                "displayName" to (user.displayName?.take(80)?.ifBlank { "HydroPure User" } ?: "HydroPure User"),
                "email" to (user.email?.take(120) ?: ""),
                "role" to if (isAdmin) UserRole.ADMIN.name else UserRole.CUSTOMER.name,
                "dealerStatus" to DealerStatus.NONE.name,
                "dailyGoalMl" to 3000L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            profileRef.set(payload).await()
        }

        val unitRef = profileRef.collection("purifiers").document("primary_unit")
        if (!unitRef.get().await().exists()) {
            val unitPayload = mapOf(
                "userId" to uid,
                "modelName" to "HydroPure Crest RO+UV+UF+ALK",
                "locationLabel" to "Kitchen",
                "tdsIn" to 460L,
                "tdsOut" to 42L,
                "phLevel" to 7.4,
                "tankLevelPct" to 84L,
                "sedimentPct" to 74L,
                "carbonPct" to 62L,
                "roMembranePct" to 86L,
                "uvLampPct" to 91L,
                "mineralPct" to 58L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            unitRef.set(unitPayload).await()
        }
    }

    // --- Profile & Dealer Actions ---

    suspend fun updateProfile(
        displayName: String,
        phone: String,
        address: String,
        dailyGoalMl: Long
    ): Result<Unit> = runSafeMutation(OperationType.UPDATE, "users") {
        val uid = requireUserId()
        val safeName = displayName.trim().take(80)
        require(safeName.isNotEmpty()) { "Display name cannot be empty." }
        val safeGoal = dailyGoalMl.coerceIn(500L, 20000L)
        val payload = mapOf(
            "displayName" to safeName,
            "phone" to phone.trim().take(25),
            "address" to address.trim().take(240),
            "dailyGoalMl" to safeGoal,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("users").document(uid).update(payload).await()
    }

    suspend fun applyForDealer(
        businessName: String,
        gstNumber: String,
        phone: String
    ): Result<Unit> = runSafeMutation(OperationType.UPDATE, "users") {
        val uid = requireUserId()
        val safeBiz = businessName.trim().take(120)
        val safeGst = gstNumber.trim().uppercase(Locale.US).take(30)
        val safePhone = phone.trim().take(25)
        require(safeBiz.length >= 2) { "Enter your business name." }
        require(safeGst.length >= 5) { "Enter a valid GST / Tax ID." }
        require(safePhone.length >= 6) { "Enter a valid contact number." }
        db.collection("users").document(uid).update(
            mapOf(
                "dealerStatus" to DealerStatus.PENDING.name,
                "businessName" to safeBiz,
                "gstNumber" to safeGst,
                "phone" to safePhone,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // --- Purifier & Consumption Tracking ---

    suspend fun logWaterIntake(addMl: Long, purifier: PurifierUnit?): Result<Unit> =
        runSafeMutation(OperationType.WRITE, "water_logs") {
            val uid = requireUserId()
            require(addMl in 50L..5000L) { "Water amount must be between 50 and 5000 mL." }
            val dateKey = todayKey()
            val docRef = db.collection("users").document(uid).collection("water_logs").document(dateKey)
            val snap = docRef.get().await()
            val currentTdsOut = purifier?.tdsOut ?: 42L
            val currentTdsIn = purifier?.tdsIn ?: 460L
            val currentPh = purifier?.phLevel ?: 7.4
            if (snap.exists()) {
                val prev = (snap.getLong("consumedMl") ?: 0L)
                val updated = (prev + addMl).coerceAtMost(50000L)
                docRef.update(
                    mapOf(
                        "consumedMl" to updated,
                        "tdsOut" to currentTdsOut,
                        "tdsIn" to currentTdsIn,
                        "phLevel" to currentPh,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to dateKey,
                        "consumedMl" to addMl,
                        "tdsOut" to currentTdsOut,
                        "tdsIn" to currentTdsIn,
                        "phLevel" to currentPh,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun updatePurifierReading(
        purifierId: String,
        modelName: String,
        locationLabel: String,
        tdsIn: Long,
        tdsOut: Long,
        phLevel: Double,
        tankLevelPct: Long
    ): Result<Unit> = runSafeMutation(OperationType.UPDATE, "users/purifiers/$purifierId") {
        val uid = requireUserId()
        require(purifierId.isNotBlank()) { "Missing purifier ID." }
        db.collection("users").document(uid).collection("purifiers").document(purifierId).update(
            mapOf(
                "modelName" to modelName.trim().ifBlank { "HydroPure Crest RO+UV" }.take(100),
                "locationLabel" to locationLabel.trim().ifBlank { "Kitchen" }.take(60),
                "tdsIn" to tdsIn.coerceIn(0L, 5000L),
                "tdsOut" to tdsOut.coerceIn(0L, 2000L),
                "phLevel" to phLevel.coerceIn(0.0, 14.0),
                "tankLevelPct" to tankLevelPct.coerceIn(0L, 100L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun updateFilterStage(
        purifierId: String,
        fieldKey: String,
        newPercent: Long
    ): Result<Unit> = runSafeMutation(OperationType.UPDATE, "users/purifiers/$purifierId") {
        val uid = requireUserId()
        val allowedFields = setOf("sedimentPct", "carbonPct", "roMembranePct", "uvLampPct", "mineralPct")
        require(fieldKey in allowedFields) { "Invalid filter stage." }
        db.collection("users").document(uid).collection("purifiers").document(purifierId).update(
            mapOf(
                fieldKey to newPercent.coerceIn(0L, 100L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // --- Cart & Checkout ---

    suspend fun addToCart(
        product: CatalogProduct,
        quantityToAdd: Long,
        useDealerPricing: Boolean
    ): Result<Unit> = runSafeMutation(OperationType.WRITE, "users/cart") {
        val uid = requireUserId()
        val unitPrice = if (useDealerPricing) product.wholesalePriceInr.toLong() else product.retailPriceInr.toLong()
        val docRef = db.collection("users").document(uid).collection("cart").document(product.id)
        val snap = docRef.get().await()
        if (snap.exists()) {
            val prevQty = snap.getLong("quantity") ?: 0L
            val nextQty = (prevQty + quantityToAdd).coerceIn(1L, 500L)
            docRef.update(
                mapOf(
                    "unitPriceInr" to unitPrice,
                    "quantity" to nextQty,
                    "bulkOrder" to useDealerPricing,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            val initialQty = quantityToAdd.coerceIn(1L, 500L)
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "productId" to product.id,
                    "productName" to product.name.take(120),
                    "category" to product.category.name,
                    "unitPriceInr" to unitPrice,
                    "mrpInr" to product.mrpInr.toLong(),
                    "wholesalePriceInr" to product.wholesalePriceInr.toLong(),
                    "quantity" to initialQty,
                    "bulkOrder" to useDealerPricing,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun updateCartQty(cartItemId: String, newQty: Long): Result<Unit> =
        runSafeMutation(OperationType.UPDATE, "users/cart/$cartItemId") {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("cart").document(cartItemId)
            if (newQty <= 0L) {
                ref.delete().await()
            } else {
                ref.update(
                    mapOf(
                        "quantity" to newQty.coerceIn(1L, 500L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun removeFromCart(cartItemId: String): Result<Unit> =
        runSafeMutation(OperationType.DELETE, "users/cart/$cartItemId") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("cart").document(cartItemId).delete().await()
        }

    suspend fun placeOrder(
        profile: UserProfile,
        cartItems: List<CartItem>,
        shippingAddress: String,
        paymentMethod: PaymentMethod,
        isDealerOrder: Boolean
    ): Result<String> {
        val path = "orders"
        return try {
            val uid = requireUserId()
            require(cartItems.isNotEmpty()) { "Your cart is empty." }
            val safeAddr = shippingAddress.trim().take(240)
            require(safeAddr.length >= 6) { "Enter a complete delivery address." }

            val summary = cartItems.joinToString(", ") { "${it.productName} x${it.quantity}" }.take(1000)
            val totalCount = cartItems.sumOf { it.quantity }.coerceIn(1L, 5000L)
            val totalInr = cartItems.sumOf { item ->
                val price = if (isDealerOrder && profile.approvedDealer) item.wholesalePriceInr else item.unitPriceInr
                price * item.quantity
            }.coerceIn(1L, 10000000L)

            val payRef = when (paymentMethod) {
                PaymentMethod.RAZORPAY_TEST -> "pay_test_${System.currentTimeMillis().toString().takeLast(8)}"
                PaymentMethod.UPI_TEST -> "upi_test_${System.currentTimeMillis().toString().takeLast(8)}"
                PaymentMethod.COD -> "cod_pending"
            }

            val orderRef = db.collection("orders").document()
            val batch = db.batch()
            batch.set(
                orderRef,
                mapOf(
                    "userId" to uid,
                    "customerName" to profile.displayName.ifBlank { "HydroPure User" }.take(100),
                    "customerEmail" to profile.email.take(120),
                    "orderType" to if (isDealerOrder && (profile.approvedDealer || isCurrentUserAdmin())) "DEALER_BULK" else "CUSTOMER",
                    "itemsSummary" to summary,
                    "itemCount" to totalCount,
                    "totalInr" to totalInr,
                    "shippingAddress" to safeAddr,
                    "paymentMethod" to paymentMethod.name,
                    "paymentRef" to payRef,
                    "status" to OrderStatus.PLACED.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val cartCollection = db.collection("users").document(uid).collection("cart")
            cartItems.forEach { item ->
                if (item.id.isNotBlank()) {
                    batch.delete(cartCollection.document(item.id))
                }
            }
            batch.commit().await()
            Result.success(orderRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelOwnOrder(orderId: String): Result<Unit> =
        runSafeMutation(OperationType.UPDATE, "orders/$orderId") {
            requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to OrderStatus.CANCELLED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- Service Booking ---

    suspend fun createServiceBooking(
        customerName: String,
        phone: String,
        address: String,
        serviceType: ServiceType,
        purifierModel: String,
        preferredDate: String,
        preferredSlot: String,
        notes: String
    ): Result<Unit> = runSafeMutation(OperationType.CREATE, "service_bookings") {
        val uid = requireUserId()
        require(customerName.trim().isNotEmpty()) { "Enter your name." }
        require(phone.trim().length >= 6) { "Enter a valid phone number." }
        require(address.trim().length >= 6) { "Enter a valid service address." }
        val docRef = db.collection("service_bookings").document()
        val payload = mapOf(
            "userId" to uid,
            "customerName" to customerName.trim().take(100),
            "phone" to phone.trim().take(25),
            "address" to address.trim().take(240),
            "serviceType" to serviceType.name,
            "purifierModel" to purifierModel.trim().ifBlank { "HydroPure Purifier" }.take(100),
            "preferredDate" to preferredDate.trim().take(30),
            "preferredSlot" to preferredSlot.trim().take(40),
            "notes" to notes.trim().take(300),
            "status" to ServiceStatus.REQUESTED.name,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != "" || it == notes.trim() }
        docRef.set(payload).await()
    }

    suspend fun cancelOwnBooking(bookingId: String): Result<Unit> =
        runSafeMutation(OperationType.UPDATE, "service_bookings/$bookingId") {
            requireUserId()
            db.collection("service_bookings").document(bookingId).update(
                mapOf(
                    "status" to ServiceStatus.CANCELLED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- Admin Actions ---

    suspend fun adminUpdateDealerStatus(
        targetUserId: String,
        approve: Boolean
    ): Result<Unit> = runSafeMutation(OperationType.UPDATE, "users/$targetUserId") {
        requireUserId()
        db.collection("users").document(targetUserId).update(
            mapOf(
                "role" to if (approve) UserRole.DEALER.name else UserRole.CUSTOMER.name,
                "dealerStatus" to if (approve) DealerStatus.APPROVED.name else DealerStatus.REJECTED.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun adminUpdateOrderStatus(
        orderId: String,
        status: OrderStatus
    ): Result<Unit> = runSafeMutation(OperationType.UPDATE, "orders/$orderId") {
        requireUserId()
        db.collection("orders").document(orderId).update(
            mapOf(
                "status" to status.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun adminUpdateBookingStatus(
        bookingId: String,
        status: ServiceStatus,
        technicianNote: String
    ): Result<Unit> = runSafeMutation(OperationType.UPDATE, "service_bookings/$bookingId") {
        requireUserId()
        db.collection("service_bookings").document(bookingId).update(
            mapOf(
                "status" to status.name,
                "technicianNote" to technicianNote.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private suspend fun runSafeMutation(
        op: OperationType,
        path: String,
        block: suspend () -> Unit
    ): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
