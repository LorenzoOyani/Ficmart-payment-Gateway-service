package com.org.application.dto;

import java.time.Instant;

public record AuthorizePaymentResult(
        String providerReference,
        String providerTransactionId,
        String checkoutUrl,
        String clientSecret,
        Instant createdAt,
        Instant expiresAt
) implements PaymentStartResult {
}
