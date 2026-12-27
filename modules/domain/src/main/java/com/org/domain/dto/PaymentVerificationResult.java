package com.org.domain.dto;

import java.time.Instant;

public record PaymentVerificationResult(
        String providerReference,
        String status,
        long amountInMinorUnits,
        String currency,
        Instant paidAt
) {
}
