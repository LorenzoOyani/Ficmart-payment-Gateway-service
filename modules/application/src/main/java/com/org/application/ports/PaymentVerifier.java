package com.org.application.ports;

import com.org.domain.dto.PaymentVerificationResult;

public interface PaymentVerifier {
    PaymentVerificationResult verifyPayment(String providerReference);
}
