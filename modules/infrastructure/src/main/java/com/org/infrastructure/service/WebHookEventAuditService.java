package com.org.infrastructure.service;

import com.org.domain.enums.ErrorCode;
import com.org.domain.exception.DomainEventsException;
import com.org.persistence.entities.WebhookEventAudit;
import com.org.persistence.repository.WebhookEventAuditRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;


@Service
public class WebHookEventAuditService {

    private final WebhookEventAuditRepository webhookEventAuditRepository;

    public WebHookEventAuditService(WebhookEventAuditRepository webhookEventAuditRepository) {
        this.webhookEventAuditRepository = webhookEventAuditRepository;
    }

    @Transactional
    public void markProcessed(String provider, String deduplicationKey) {
        WebhookEventAudit audit = findAudit(provider, deduplicationKey);
        audit.markProcessed();

    }

    @Transactional
    public void markIgnored(String provider, String deduplicationKey, String reason) {

        WebhookEventAudit audit = findAudit(provider, deduplicationKey);
        audit.markIgnored(reason);
    }

    @Transactional
    public void markFailed(String provider, String deduplicationKey, String error) {

        WebhookEventAudit audit = findAudit(provider, deduplicationKey);
        audit.markFailed(error);
    }
    private WebhookEventAudit findAudit(String provider, String deduplicationKey) {
        return webhookEventAuditRepository.findByProviderAndDeduplicationKey(
                provider, deduplicationKey).orElseThrow(
                ()-> new DomainEventsException(ErrorCode.WEBHOOK_EVENT_NOT_FOUND, "Webhook Event Not Found")
        );
    }
}


