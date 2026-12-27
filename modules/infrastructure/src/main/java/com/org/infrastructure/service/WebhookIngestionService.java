package com.org.infrastructure.service;

import com.org.domain.enums.ErrorCode;
import com.org.domain.exception.DomainEventsException;
import com.org.infrastructure.outbox.WebhookOutboxRepository;
import com.org.persistence.repository.WebhookEventAuditRepository;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class WebhookIngestionService {

    private static final String PROVIDER = "PAYSTACK";

    private final PayStackWebhookPayloadValidator payloadValidator;
    private final WebhookEventAuditRepository eventAuditRepository;
    private final WebhookOutboxRepository webHookoutboxRepository;

    public WebhookIngestionService(PayStackWebhookPayloadValidator payloadValidator, WebhookEventAuditRepository eventAuditRepository, WebhookOutboxRepository outboxRepository) {
        this.payloadValidator = payloadValidator;
        this.eventAuditRepository = eventAuditRepository;
        this.webHookoutboxRepository = outboxRepository;
    }

    public void recieveWebhook(String rawPayload){
        try{
            var validated = payloadValidator.validate(rawPayload);
            String eventType = validated.eventType();
            String transactionReference = validated.referenceId();

            String deduplicationKey = eventType + ":" + validated.providerTransactionId();

            if (!validated.isSupported()) {
                return;
            }

            eventAuditRepository.insertIfAbsent(
                    UUID.randomUUID(),
                    PROVIDER,
                    deduplicationKey,
                    eventType,
                    transactionReference,
                    rawPayload,
                    Instant.now());


            webHookoutboxRepository.insertIfAbsent(
                    UUID.randomUUID(),
                    PROVIDER,
                    deduplicationKey,
                    eventType,
                    deduplicationKey,
                    transactionReference,
                    rawPayload
                    );

        } catch (Exception exception) {
            throw DomainEventsException.of(ErrorCode.WEBHOOK_PROCESSING_FAILED,
                    "Unable to process Paystack webhook payload: " + exception);
        }
        }

    }

