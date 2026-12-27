package com.org.domain.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentInitiationRequest(
        UUID paymentId,
        String email,
        BigDecimal amount,
        String currency,
        String reference
) {
}
