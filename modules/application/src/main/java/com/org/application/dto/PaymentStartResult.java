package com.org.application.dto;

public sealed interface PaymentStartResult permits CheckoutResult, AuthorizePaymentResult, BankTransferResult {
}
