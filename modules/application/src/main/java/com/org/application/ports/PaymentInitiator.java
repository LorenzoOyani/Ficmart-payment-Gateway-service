package com.org.application.ports;

import com.org.domain.dto.PaymentInitiationRequest;
import com.org.domain.dto.PaymentInitiationResult;

public interface PaymentInitiator {
    PaymentInitiationResult initiatePayment(PaymentInitiationRequest request);
}
