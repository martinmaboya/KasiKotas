// src/main/java/kasiKotas/model/Order.java
package kasiKotas.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Represents a customer's order in the KasiKotas system.
 */
@Entity
@Table(
    name = "orders",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_orders_user_idempotency_key",
        columnNames = {"user_id", "idempotency_key"}
    )
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Many-to-one relationship with User
    @ManyToOne(fetch = FetchType.LAZY)
    // DBA: user_id made nullable (2024) to support guest orders; authenticated orders always have a user
    @JoinColumn(name = "user_id", nullable = true)
    @JsonIgnoreProperties({
            "hibernateLazyInitializer",
            "handler",
            "orders",
            "password",
            "version"
    })
    private User user;

    @Column(name = "order_date", nullable = false)
    private LocalDateTime orderDate;

    /**
     * Order fulfilment status.
     *
     * Payment status is handled separately by Payment.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    @Column(nullable = false)
    private Double totalAmount;

    /**
     * Compatibility mapping for the legacy orders.payment_method column.
     * Payment remains the source of truth for payment processing.
     */
    @Enumerated(EnumType.STRING)
    @JsonIgnore
    @Column(name = "payment_method", nullable = false)
    private PaymentMethod paymentMethod;

    @Column(columnDefinition = "TEXT")
    private String shippingAddress;

    /*
     * PAYMENT
     *
     * Payment information is stored in the Payment entity.
     *
     * Order:
     *   PENDING
     *   PROCESSING
     *   READY
     *   DELIVERED
     *
     * Payment:
     *   PENDING
     *   PAID
     *   FAILED
     *   CANCELLED
     *   REFUNDED
     */
    @OneToOne(
            mappedBy = "order",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    @JsonIgnore
    private Payment payment;

    // EFT orders store the bank account selected at order creation time.
    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "eft_bank_details_id",
            insertable = false,
            updatable = false
    )
    @JsonIgnoreProperties({
            "hibernateLazyInitializer",
            "handler"
    })
    private BankDetails eftBankDetails;

    // Snapshot of the bank details at the time of order creation.
    @Column(name = "eft_bank_details_id")
    private Long eftBankDetailsId;

    @Column(name = "eft_bank_name")
    private String eftBankName;

    @Column(name = "eft_account_name")
    private String eftAccountName;

    @Column(name = "eft_account_number")
    private String eftAccountNumber;

    @Column(name = "eft_shap_id")
    private String eftShapId;

    @Column(name = "eft_branch_code")
    private String eftBranchCode;

    // DELIVERY or COLLECTION
    @Column
    private String deliveryMethod;

    // Scheduled delivery time
    @Column(name = "scheduled_delivery_time")
    private LocalDateTime scheduledDeliveryTime;

    // Promo code
    @Column
    private String promoCode;

    // Order subtotal before delivery and discount
    @Column
    private Double subtotal;

    // Delivery fee
    @Column
    private Double deliveryFee;

    // Discount amount
    @Column
    private Double discountAmount;

    // Order items
    @OneToMany(
            mappedBy = "order",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    @JsonIgnoreProperties("order")
    private List<OrderItem> orderItems;

    /*
     * Prevents duplicate order creation when the same
     * checkout request is submitted more than once.
     */
    @Column(name = "idempotency_key")
    private String idempotencyKey;

    @Column(name = "guest_name")
    private String guestName;

    @Column(name = "guest_phone")
    private String guestPhone;

    @Column(name = "guest_email")
    private String guestEmail;

    @Column(name = "is_guest_order", nullable = false)
    @Builder.Default
    private Boolean isGuestOrder = false;

    @Column(name = "order_number", unique = true)
    private String orderNumber;

    @Column(name = "payload_hash", length = 64)
    private String payloadHash;

    /*
     * Optimistic locking.
     */
    @Version
    private Long version;

    @PrePersist
    protected void generateOrderNumber() {
        if (this.orderNumber == null) {
            this.orderNumber = "KK-" + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd")) + "-" + String.format("%06d", (long)(Math.random() * 1_000_000));
        }
    }

    /**
     * Order fulfilment statuses.
     */
    public enum OrderStatus {
        PENDING,
        PROCESSING,
        READY,
        OUT_FOR_DELIVERY,
        DELIVERED,
        COLLECTED,
        CANCELLED
    }

    @JsonProperty("paymentMethod")
    public PaymentMethod getApiPaymentMethod() {
        if (this.payment != null && this.payment.getPaymentMethod() != null) {
            return this.payment.getPaymentMethod();
        }
        return this.paymentMethod;
    }

    @JsonProperty("paymentStatus")
    public PaymentStatus getApiPaymentStatus() {
        if (this.payment != null && this.payment.getStatus() != null) {
            return this.payment.getStatus();
        }
        return PaymentStatus.PENDING;
    }

    public boolean hasPromoCode() {
        return this.promoCode != null
                && !this.promoCode.trim().isEmpty();
    }

    /**
     * Custom getter for EFT bank details.
     *
     * Reconstructs the BankDetails object from the
     * snapshot stored on the order.
     */
    public BankDetails getEftBankDetails() {

        if (!hasEftBankDetailsSnapshot()) {
            return null;
        }

        return BankDetails.builder()
                .id(this.eftBankDetailsId)
                .bankName(this.eftBankName)
                .accountName(this.eftAccountName)
                .accountNumber(this.eftAccountNumber)
                .shapId(this.eftShapId)
                .branchCode(this.eftBranchCode)
                .build();
    }

    /**
     * Custom setter for EFT bank details.
     *
     * Stores a snapshot of the bank information on the order.
     */
    public void setEftBankDetails(BankDetails eftBankDetails) {

        if (eftBankDetails == null) {

            this.eftBankDetailsId = null;
            this.eftBankName = null;
            this.eftAccountName = null;
            this.eftAccountNumber = null;
            this.eftShapId = null;
            this.eftBranchCode = null;
            this.eftBankDetails = null;

            return;
        }

        this.eftBankDetailsId = eftBankDetails.getId();
        this.eftBankName = eftBankDetails.getBankName();
        this.eftAccountName = eftBankDetails.getAccountName();
        this.eftAccountNumber = eftBankDetails.getAccountNumber();
        this.eftShapId = eftBankDetails.getShapId();
        this.eftBranchCode = eftBankDetails.getBranchCode();
    }

    private boolean hasEftBankDetailsSnapshot() {

        return eftBankName != null
                || eftAccountName != null
                || eftAccountNumber != null
                || eftShapId != null
                || eftBranchCode != null;
    }
}