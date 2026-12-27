package com.org.application.dto;

import java.time.Instant;

public record PaymentAuthorizeResult(
        String providerAuthorizationReference,

        String providerTransactionId,


        Instant createdAt,

        Instant expiresAt
) {
}
