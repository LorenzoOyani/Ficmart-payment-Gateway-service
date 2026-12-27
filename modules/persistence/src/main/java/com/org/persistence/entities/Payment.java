
package com.org.persistence.entities;

import com.org.domain.enums.PaymentProvider;
import com.org.domain.enums.PaymentStatus;
import com.org.domain.exception.PaymentStatusException;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;
import java.util.UUID;

@Getter
@NoArgsConstructor
@Entity
@Table(
        name = "payments",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_payment_merchant_order",
                        columnNames = {"merchant_id", "order_id"}
                ),
                @UniqueConstraint(
                        name = "uk_payment_merchant_idempotency",
                        columnNames = {"merchant_id", "idempotency_key"}
                )
        },
        indexes = {
                @Index(
                        name = "idx_payment_merchant",
                        columnList = "merchant_id"
                ),
                @Index(
                        name = "idx_payment_customer",
                        columnList = "customer_id"
                ),
                @Index(
                        name = "idx_payment_status",
                        columnList = "payment_status"
                ),
                @Index(
                        name = "idx_payment_created_at",
                        columnList = "created_at"
                )
        }
)
public class Payment {

    @Id
    @UuidGenerator
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    // Business ownership
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "merchant_id",
            nullable = false,
            updatable = false
    )
    private Merchant merchant;

    @Column(name = "customer_id", nullable = false)
    private String customerId;

    @Column(name = "order_id", nullable = false, updatable = false)
    private String orderId;

    // Financial information
    @Column(name = "amount", nullable = false)
    private long amount;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    // Payment lifecycle
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false)
    private PaymentStatus paymentStatus;

    // Provider information
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_provider", nullable = false)
    private PaymentProvider paymentProvider;

    // Idempotency
    @Column(name = "idempotency_key", nullable = false, updatable = false)
    private String idempotencyKey;

    // Provider-independent references
    @Column(name = "provider_reference", unique = true)
    private String paymentReference;

    // Failure information
    @Column(name = "failure_code")
    private String failureCode;

    @Column(name = "failure_message", length = 1000)
    private String failureMessage;

    // Lifecycle timestamps
    @Column(name = "authorized_at")
    private Instant authorizedAt;

    @Column(name = "succeeded_at")
    private Instant succeededAt;

    @Column(name = "failed_at")
    private Instant failedAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // Optimistic concurrency control
    @Version
    private Long version;

    public Payment(
            Merchant merchant,
            String customerId,
            String orderId,
            long amount,
            String currency,
            PaymentProvider paymentProvider,
            String idempotencyKey,
            Instant expiresAt
    ) {
        this.merchant = merchant;
        this.customerId = customerId;
        this.orderId = orderId;
        this.amount = amount;
        this.currency = currency;
        this.paymentProvider = paymentProvider;
        this.idempotencyKey = idempotencyKey;
        this.paymentStatus = PaymentStatus.PENDING;
        this.expiresAt = expiresAt;
    }

    public static Payment create(
            Merchant merchant,
            String customerId,
            String orderId,
            long amount,
            String currency,
            PaymentProvider provider,
            String idempotencyKey,
            Instant expiresAt
    ) {
        if (amount <= 0) {
            throw new IllegalArgumentException(
                    "Payment amount must be greater than zero"
            );
        }

        if (merchant == null || merchant.getId() == null) {
            throw new IllegalArgumentException(
                    "Merchant ID is required"
            );
        }

        if (currency == null || !currency.matches("[A-Z]{3}")) {
            throw new IllegalArgumentException(
                    "A valid ISO currency code is required"
            );
        }

        if (provider == null) {
            throw new IllegalArgumentException(
                    "Payment provider is required"
            );
        }

        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException(
                    "Idempotency key is required"
            );
        }

        return new Payment(
                merchant,
                customerId,
                orderId,
                amount,
                currency,
                provider,
                idempotencyKey,
                expiresAt
        );
    }

    public void assignProviderReference(String reference) {
        if (reference == null || reference.isBlank()) {
            throw new IllegalArgumentException(
                    "Provider reference is required"
            );
        }

        if (this.paymentReference != null) {
            throw new PaymentStatusException(
                    "Provider reference has already been assigned"
            );
        }

        this.paymentReference = reference;
    }

    public void markProcessing() {
        requireStatus(PaymentStatus.PENDING);
        this.paymentStatus = PaymentStatus.PROCESSING;
    }

    public void markAuthorized(Instant authorizedAt) {
        requireStatus(PaymentStatus.PROCESSING);

        this.paymentStatus = PaymentStatus.AUTHORIZED;
        this.authorizedAt = authorizedAt;
    }

    public void markSucceeded(Instant succeededAt) {
        if (paymentStatus != PaymentStatus.PROCESSING
                && paymentStatus != PaymentStatus.AUTHORIZED) {
            throw new PaymentStatusException(
                    "Payment cannot be marked successful from "
                            + paymentStatus
            );
        }

        this.paymentStatus = PaymentStatus.SUCCEEDED;
        this.succeededAt = succeededAt;
        clearFailure();
    }

    public void markFailed(String failureCode, String failureMessage) {
        if (paymentStatus == PaymentStatus.SUCCEEDED
                || paymentStatus == PaymentStatus.REFUNDED
                || paymentStatus == PaymentStatus.CANCELLED) {
            throw new PaymentStatusException(
                    "Cannot fail a completed or cancelled payment"
            );
        }

        this.paymentStatus = PaymentStatus.FAILED;
        this.failureCode = failureCode;
        this.failureMessage = failureMessage;
        this.failedAt = Instant.now();
    }

    public void markCancelled(Instant cancelledAt) {
        if (paymentStatus == PaymentStatus.SUCCEEDED
                || paymentStatus == PaymentStatus.REFUNDED) {
            throw new PaymentStatusException(
                    "Cannot cancel a completed payment"
            );
        }

        this.paymentStatus = PaymentStatus.CANCELLED;
        this.cancelledAt = cancelledAt;
    }

    private void clearFailure() {
        this.failureCode = null;
        this.failureMessage = null;
        this.failedAt = null;
    }

    private void requireStatus(PaymentStatus expected) {
        if (this.paymentStatus != expected) {
            throw new PaymentStatusException(
                    "Expected payment status " + expected
                            + " but found " + this.paymentStatus
            );
        }
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
