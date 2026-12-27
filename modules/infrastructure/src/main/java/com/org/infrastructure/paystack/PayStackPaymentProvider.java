package com.org.infrastructure.paystack;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.org.application.dto.providerDTO.*;
import com.org.application.ports.PaymentInitiator;
import com.org.application.ports.PaymentRefunder;
import com.org.application.ports.PaymentVerifier;
import com.org.domain.dto.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.RoundingMode;
import java.time.Instant;

@Component
public class PayStackPaymentProvider implements
        PaymentInitiator, PaymentVerifier, PaymentRefunder {

    private final RestClient restClient;


    public PayStackPaymentProvider(@Value("${paystack.api.base-url}") String baseUrl,
                                   @Value("${paystack.api.secret-key}") String secretKey) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader(
                        "Authorization",
                        "Bearer " + secretKey)
                .build();
    }

    @Override
    public PaymentInitiationResult initiatePayment(PaymentInitiationRequest request) {
        long amountInMicroUnits = request
                .amount().movePointRight(2)
                .setScale(0, RoundingMode.UNNECESSARY)
                .longValueExact();

        PaystackInitializeRequest body = new PaystackInitializeRequest(
                request.email(),
                amountInMicroUnits,
                request.currency(),
                request.reference()
        );

        PaystackInitializeResponse response = restClient.post().uri(
                        "/transaction/initialize"
                ).body(body)
                .retrieve()
                .body(PaystackInitializeResponse.class);

        if (response == null || !response.status || response.data == null){
            throw new IllegalArgumentException("paystack cannot initialize this transaction");
        }

        return new PaymentInitiationResult(response.data.reference, response.data().authorizationUrl);
    }

    @Override
    public PaymentVerificationResult verifyPayment(String providerReference) {

        PaystackVerifyResponse response = restClient.get()
                .uri("/transaction/verify/{reference}", providerReference)
                .retrieve()
                .body(PaystackVerifyResponse.class);

        if (response == null || !response.status() || response.data() == null || response.message() == null) {
            throw new IllegalStateException(
                    "Paystack verification request was unsuccessful");
        }

        PaystackTransactionData data = response.data();

        return new PaymentVerificationResult(
                data.reference(),
                data.status(),
                data.amount(),
                data.currency(), data.paidAt());

    }

    @Override
    public ProviderRefundResult refund(ProviderRefundCommand cmd) {
        return null;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record PaystackInitializeRequest(
            String email,
            long amount,
            String currency,
            String reference) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record PaystackInitializeResponse(
            boolean status,
            String message,
            PaystackInitializeData data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record PaystackInitializeData(
            @JsonProperty("authorization_url") String authorizationUrl, String reference) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record PaystackVerifyResponse(
            boolean status,
            String message,
            PaystackTransactionData data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record PaystackTransactionData(
            String status,
            String reference,
            long amount,
            String currency,
            @JsonProperty("paid_at") Instant paidAt) {
    }
}

