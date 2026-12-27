package com.org.infrastructure.util;

import com.org.domain.enums.PaymentProviderType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class PaymentProviderRegistry {

    Map<PaymentProviderType, PaymentGateway> providers;

    public PaymentProviderRegistry(List<PaymentGateway> providers) {
        this.providers = providers.stream()
                .collect(
                        Collectors.toUnmodifiableMap(
                                PaymentGateway::providerType, Function.identity()
                        )
                );
    }

    public PaymentGateway getProvider(PaymentProviderType providerType) {
        PaymentGateway  paymentGateway = providers.get(providerType);

        if (paymentGateway == null) {
            throw new UnsupportedOperationException("Provider " + providerType + " not supported");
        }

        return paymentGateway;
    }


    public <T> T getCapability(
            PaymentProviderType type,
            Class<T> capability
    ) {
        PaymentGateway provider = getProvider(type);

        if (!capability.isInstance(provider)) {
            throw new UnsupportedOperationException(
                    type + " does not support " + capability.getSimpleName()
            );
        }

        return capability.cast(provider);
    }
}
