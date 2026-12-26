package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val ADMIN_EMAIL = "srisaraswathi717@gmail.com"

enum class UserRole(val label: String) {
    CUSTOMER("Customer"),
    DEALER("Dealer"),
    ADMIN("Admin");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: CUSTOMER
    }
}

enum class DealerStatus(val label: String) {
    NONE("Not Applied"),
    PENDING("Pending Review"),
    APPROVED("Approved Dealer"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): DealerStatus =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class OrderStatus(val label: String) {
    PLACED("Placed"),
    CONFIRMED("Confirmed"),
    SHIPPED("Shipped"),
    DELIVERED("Delivered"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PLACED
    }
}

enum class PaymentMethod(val label: String, val subtitle: String) {
    RAZORPAY_TEST("Razorpay Test Mode", "rzp_test_ card, netbanking & wallet"),
    UPI_TEST("UPI Test Checkout", "Instant simulated UPI intent"),
    COD("Cash on Delivery", "Pay technician on doorstep delivery");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: RAZORPAY_TEST
    }
}

enum class ServiceType(val label: String, val priceInr: Int, val estDuration: String) {
    INSTALLATION("Installation", 499, "60–90 mins"),
    FILTER_REPLACEMENT("Filter Replacement", 399, "45 mins"),
    RO_REPAIR("RO Repair", 349, "60 mins"),
    AMC_CHECKUP("AMC Checkup", 299, "40 mins"),
    TDS_CALIBRATION("TDS Calibration", 249, "30 mins");

    companion object {
        fun fromRaw(raw: String?): ServiceType =
            entries.firstOrNull { it.name == raw } ?: FILTER_REPLACEMENT
    }
}

enum class ServiceStatus(val label: String) {
    REQUESTED("Requested"),
    ASSIGNED("Assigned"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String?): ServiceStatus =
            entries.firstOrNull { it.name == raw } ?: REQUESTED
    }
}

enum class ProductCategory(val label: String) {
    ALL("All"),
    PURIFIERS("Purifiers"),
    DISPENSERS("Dispensers"),
    PUMPS("Pumps"),
    FILTERS("Filters"),
    SPARES("Spares")
}

data class CatalogProduct(
    val id: String,
    val name: String,
    val brand: String,
    val category: ProductCategory,
    val mrpInr: Int,
    val retailPriceInr: Int,
    val wholesalePriceInr: Int,
    val moqUnits: Int,
    val rating: Double,
    val reviewCount: Int,
    val specs: String,
    val warranty: String,
    val stockQty: Int
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val address: String = "",
    val role: String = UserRole.CUSTOMER.name,
    val dealerStatus: String = DealerStatus.NONE.name,
    val businessName: String = "",
    val gstNumber: String = "",
    val dailyGoalMl: Long = 3000L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = UserRole.fromRaw(role)
    val parsedDealerStatus: DealerStatus get() = DealerStatus.fromRaw(dealerStatus)
    val approvedDealer: Boolean get() = parsedDealerStatus == DealerStatus.APPROVED
}

@Keep
@IgnoreExtraProperties
data class PurifierUnit(
    @DocumentId val id: String = "",
    val userId: String = "",
    val modelName: String = "",
    val locationLabel: String = "",
    val tdsIn: Long = 480L,
    val tdsOut: Long = 42L,
    val phLevel: Double = 7.4,
    val tankLevelPct: Long = 82L,
    val sedimentPct: Long = 76L,
    val carbonPct: Long = 68L,
    val roMembranePct: Long = 84L,
    val uvLampPct: Long = 91L,
    val mineralPct: Long = 62L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WaterLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val consumedMl: Long = 0L,
    val tdsOut: Long = 42L,
    val tdsIn: Long = 480L,
    val phLevel: Double = 7.4,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productName: String = "",
    val category: String = "",
    val unitPriceInr: Long = 0L,
    val mrpInr: Long = 0L,
    val wholesalePriceInr: Long = 0L,
    val quantity: Long = 1L,
    val bulkOrder: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerEmail: String = "",
    val orderType: String = "CUSTOMER",
    val itemsSummary: String = "",
    val itemCount: Long = 1L,
    val totalInr: Long = 0L,
    val shippingAddress: String = "",
    val paymentMethod: String = PaymentMethod.RAZORPAY_TEST.name,
    val paymentRef: String = "",
    val status: String = OrderStatus.PLACED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: OrderStatus get() = OrderStatus.fromRaw(status)
    val parsedPayment: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
}

@Keep
@IgnoreExtraProperties
data class ServiceBooking(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val phone: String = "",
    val address: String = "",
    val serviceType: String = ServiceType.FILTER_REPLACEMENT.name,
    val purifierModel: String = "",
    val preferredDate: String = "",
    val preferredSlot: String = "",
    val notes: String = "",
    val status: String = ServiceStatus.REQUESTED.name,
    val technicianNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: ServiceType get() = ServiceType.fromRaw(serviceType)
    val parsedStatus: ServiceStatus get() = ServiceStatus.fromRaw(status)
}
