package com.org.persistence.entities;

import com.org.domain.enums.PaymentAttemptStatus;
import com.org.domain.enums.PaymentProvider;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "payment_attempts",
        indexes = {
                @Index(
                        name = "idx_attempt_payment",
                        columnList = "payment_id"
                ),
                @Index(
                        name = "idx_attempt_provider_reference",
                        columnList = "provider, provider_reference"
                )
        }
)
public class PaymentAttempt {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_id", nullable = false)
    private Payment payment;

    @Enumerated(EnumType.STRING)
    @Column(name = "provider", nullable = false)
    private PaymentProvider provider;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentAttemptStatus status;

    @Column(name = "provider_reference")
    private String providerReference;

    @Column(name = "provider_checkout_id")
    private String providerCheckoutId;

    @Column(name = "checkout_url")
    private String checkoutUrl;

    private Instant createdAt;
    private Instant updatedAt;
    private Instant expiresAt;
    private Instant succeededAt;

    private String failureCode;
    private String failureMessage;

    @Version
    private Long version;

    protected PaymentAttempt() {}

}
