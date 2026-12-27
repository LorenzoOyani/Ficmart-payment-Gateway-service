package com.org.persistence.entities;


import com.org.domain.model.WebhookEventAuditStatus;
import jakarta.persistence.*;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;


@Getter
@Table(name = "webhook_event_audit", indexes = {
        @Index (name = "deduplication_key", columnList = "deduplication_key"),

        @Index(name = "provider", columnList = "provider")
})
public class WebhookEventAudit {
    @Id
    private UUID id;

    @Column(name = "provider")
    private String provider;

    @Column(name = "deduplication_key")
    private String deduplicationKey;

    @Column(name = "event_type")
    private String eventType;

    @Column(name = "transaction_reference")
    private String transactionReference;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(name = "processing_status")
    private WebhookEventAuditStatus processingStatus;

    private int attempts;

    @Column(name = "last_error")
    private String lastError;

    @Column(name = "received_at")
    private Instant receivedAt;

    @Column(name = "processed_at")
    private Instant processedAt;



    public static WebhookEventAudit create(String provider, String deduplicationKey, String eventType,
                                           String transactionReference, String payload) {

        WebhookEventAudit audit = new WebhookEventAudit();
        audit.id = UUID.randomUUID();
        audit.provider = provider;
        audit.deduplicationKey = deduplicationKey;
        audit.eventType = eventType;
        audit.transactionReference = transactionReference;
        audit.payload = payload;
        audit.processingStatus = WebhookEventAuditStatus.RECEIVED;
        audit.attempts = 0;
        audit.receivedAt = Instant.now();

        return audit;
    }

    public void markProcessing() {
        this.processingStatus = WebhookEventAuditStatus.PROCESSING;
        this.attempts++;
        this.lastError = null;
    }

    public void markProcessed() {
        this.processingStatus = WebhookEventAuditStatus.PROCESSED;
        this.processedAt = Instant.now();
        this.lastError = null;
    }

    public void markIgnored(String reason) {
        this.processingStatus = WebhookEventAuditStatus.IGNORED;
        this.processedAt = Instant.now();
        this.lastError = reason;
    }

    public void markFailed(String error) {
        this.processingStatus = WebhookEventAuditStatus.FAILED;
        this.lastError = error;
    }

}
