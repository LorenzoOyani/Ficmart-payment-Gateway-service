
package com.org.domain.model;

import com.org.domain.enums.PaymentProvider;
import com.org.domain.enums.PaymentStatus;
import com.org.domain.exception.PaymentStatusException;
import lombok.Getter;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Getter
public class Payment {

    // Identity
    private final UUID id;

    // Business ownership
    private final UUID merchantId;
    private final String customerId;
    private final String orderId;

    // Financial information
    private final long amount;
    private final String currency;

    // Payment lifecycle
    private PaymentStatus paymentStatus;

    // Provider selection
    private final PaymentProvider paymentProvider;

    // Idempotency
    private final String idempotencyKey;

    // Provider-independent reference
    private String paymentReference;

    // Failure information
    private String failureCode;
    private String failureMessage;

    // Lifecycle timestamps
    private Instant authorizedAt;
    private Instant succeededAt;
    private Instant failedAt;
    private Instant cancelledAt;
    private final Instant expiresAt;

    // Audit timestamps
    private final Instant createdAt;
    private Instant updatedAt;

    private Payment(
            UUID id,
            UUID merchantId,
            String customerId,
            String orderId,
            long amount,
            String currency,
            PaymentStatus paymentStatus,
            PaymentProvider paymentProvider,
            String idempotencyKey,
            String paymentReference,
            String failureCode,
            String failureMessage,
            Instant authorizedAt,
            Instant succeededAt,
            Instant failedAt,
            Instant cancelledAt,
            Instant expiresAt,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.merchantId = Objects.requireNonNull(
                merchantId, "merchantId must not be null"
        );
        this.customerId = requireNonBlank(customerId, "customerId");
        this.orderId = requireNonBlank(orderId, "orderId");

        if (amount <= 0) {
            throw new IllegalArgumentException(
                    "Payment amount must be greater than zero"
            );
        }

        this.amount = amount;
        this.currency = validateCurrency(currency);

        this.paymentStatus = Objects.requireNonNull(
                paymentStatus, "paymentStatus must not be null"
        );

        this.paymentProvider = Objects.requireNonNull(
                paymentProvider, "paymentProvider must not be null"
        );

        this.idempotencyKey = requireNonBlank(
                idempotencyKey, "idempotencyKey"
        );

        this.paymentReference = paymentReference;
        this.failureCode = failureCode;
        this.failureMessage = failureMessage;

        this.authorizedAt = authorizedAt;
        this.succeededAt = succeededAt;
        this.failedAt = failedAt;
        this.cancelledAt = cancelledAt;
        this.expiresAt = expiresAt;

        this.createdAt = Objects.requireNonNull(
                createdAt, "createdAt must not be null"
        );

        this.updatedAt = Objects.requireNonNull(
                updatedAt, "updatedAt must not be null"
        );

        if (updatedAt.isBefore(createdAt)) {
            throw new IllegalArgumentException(
                    "updatedAt cannot be before createdAt"
            );
        }
    }

    // Factory method
    public static Payment create(
            UUID merchantId,
            String customerId,
            String orderId,
            long amount,
            String currency,
            PaymentProvider paymentProvider,
            String idempotencyKey,
            Instant expiresAt
    ) {
        Instant now = Instant.now();

        return new Payment(
                null,
                merchantId,
                customerId,
                orderId,
                amount,
                currency,
                PaymentStatus.PENDING,
                paymentProvider,
                idempotencyKey,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                expiresAt,
                now,
                now
        );
    }

    // Provider-independent reference assignment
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
        touch();
    }

    // Payment lifecycle transitions

    public void markProcessing() {
        requireStatus(PaymentStatus.PENDING);

        this.paymentStatus = PaymentStatus.PROCESSING;
        touch();
    }

    public void markAuthorized(Instant authorizedAt) {
        requireStatus(PaymentStatus.PROCESSING);

        this.paymentStatus = PaymentStatus.AUTHORIZED;
        this.authorizedAt = Objects.requireNonNull(
                authorizedAt, "authorizedAt must not be null"
        );

        touch();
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
        this.succeededAt = Objects.requireNonNull(
                succeededAt, "succeededAt must not be null"
        );

        clearFailure();
        touch();
    }

    public void markFailed(
            String failureCode,
            String failureMessage
    ) {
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

        touch();
    }

    public void markCancelled(Instant cancelledAt) {
        if (paymentStatus == PaymentStatus.SUCCEEDED
                || paymentStatus == PaymentStatus.REFUNDED) {
            throw new PaymentStatusException(
                    "Cannot cancel a completed payment"
            );
        }

        this.paymentStatus = PaymentStatus.CANCELLED;
        this.cancelledAt = Objects.requireNonNull(
                cancelledAt, "cancelledAt must not be null"
        );

        touch();
    }

    // Internal helpers

    private void requireStatus(PaymentStatus expected) {
        if (this.paymentStatus != expected) {
            throw new PaymentStatusException(
                    "Expected payment status " + expected
                            + " but found " + this.paymentStatus
            );
        }
    }

    private void clearFailure() {
        this.failureCode = null;
        this.failureMessage = null;
        this.failedAt = null;
    }

    private void touch() {
        this.updatedAt = Instant.now();
    }

    private static String requireNonBlank(
            String value,
            String fieldName
    ) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " must not be blank"
            );
        }

        return value;
    }

    private static String validateCurrency(String currency) {
        String value = requireNonBlank(currency, "currency");

        if (!value.matches("[A-Z]{3}")) {
            throw new IllegalArgumentException(
                    "A valid ISO currency code is required"
            );
        }

        return value;
    }
}
