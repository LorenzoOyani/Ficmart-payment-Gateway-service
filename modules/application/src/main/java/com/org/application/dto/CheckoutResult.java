package com.org.application.dto;

import java.time.Instant;

public record CheckoutResult(
        String providerReference,
        String providerTransactionId,
        String checkoutUrl,
        Instant createdAt,
        Instant expiresAt
) implements PaymentStartResult {
}
