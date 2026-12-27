package com.org.infrastructure.util;

import com.org.application.ports.PaymentProvider;
import com.org.domain.enums.PaymentProviderType;
import com.org.persistence.entities.Payment;
import com.org.domain.enums.PaymentMethod;

import java.util.Set;

public interface PaymentRoutingPolicy {

    PaymentProviderType providerType(
            Payment payment,
            PaymentMethod paymentMethod,
            Set<PaymentProvider> excludedProviders
    );

}

