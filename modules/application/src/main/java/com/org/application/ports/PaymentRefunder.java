package com.org.application.ports;

import com.org.application.dto.providerDTO.ProviderRefundCommand;
import com.org.application.dto.providerDTO.ProviderRefundResult;

public interface PaymentRefunder {
    ProviderRefundResult refund(ProviderRefundCommand cmd);
}
