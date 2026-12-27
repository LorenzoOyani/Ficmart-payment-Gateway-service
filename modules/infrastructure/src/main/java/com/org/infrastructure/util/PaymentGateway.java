package com.org.infrastructure.util;

import com.org.domain.enums.PaymentProviderType;

public interface PaymentGateway {

    PaymentProviderType providerType();

}
