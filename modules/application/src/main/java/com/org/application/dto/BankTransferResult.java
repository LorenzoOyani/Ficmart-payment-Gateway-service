package com.org.application.dto;

import java.time.Instant;

public record BankTransferResult(
        String providerReference,
        String providerTransactionId,
        String accountNumber,
        String accountName,
        String bankName,
        Instant createdAt,
        Instant expiresAt
) implements PaymentStartResult {
}
