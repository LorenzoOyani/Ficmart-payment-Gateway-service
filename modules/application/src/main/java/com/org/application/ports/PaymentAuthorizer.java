package com.org.application.ports;

import com.org.application.dto.providerDTO.PaymentProviderAuthorizeCmd;
import com.org.domain.dto.PaymentAuthorizeResponse;

public interface PaymentAuthorizer {
    PaymentAuthorizeResponse authorize(PaymentProviderAuthorizeCmd paymentAuthorizeCmd);
}
