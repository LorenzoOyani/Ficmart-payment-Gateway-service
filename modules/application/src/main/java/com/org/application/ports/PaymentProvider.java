package com.org.application.ports;


import com.org.application.dto.CancelCommand;
import com.org.application.dto.CancelRequest;
import com.org.application.dto.CancelResponse;
import com.org.application.dto.providerDTO.*;
import com.org.domain.dto.*;

public interface PaymentProvider {

    PaymentAuthorizeResponse authorize(PaymentProviderAuthorizeCmd paymentAuthorizeCmd);

    ProviderCaptureResult capture(ProviderCaptureCommand cmd);

    VoidResult voidPayment(ProviderVoidCommand cmd);

    ProviderRefundResult refund(ProviderRefundCommand cmd);

    CancelResponse cancel(CancelCommand command);

    PaymentInitiationResult initiatePayment(PaymentInitiationRequest request);

    PaymentVerificationResult verifyPayment(String providerReference);

}

