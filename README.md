# FicMart — Payment Gateway

A production-inspired **payment processing platform** built with **Java 21, Spring Boot, PostgreSQL, and Redis**, following a **modular monolith architecture**.

FicMart is designed to model the core engineering challenges involved in building modern payment infrastructure, including payment orchestration, merchant management, provider integrations, idempotency, concurrency control, webhook processing, state management, failure recovery, and reliable event delivery.

The platform provides a unified payment interface that allows merchants to initiate and manage transactions without coupling their applications to individual payment providers.

The project focuses on the engineering principles behind reliable financial systems:

- Payment lifecycle management and state transitions.
- Merchant registration and API credential management.
- Provider-agnostic payment orchestration.
- Idempotent transaction processing.
- Webhook ingestion, validation, and event auditing.
- Reliable asynchronous processing using the transactional outbox pattern.
- Concurrency control and database consistency.
- Retry mechanisms and failure recovery.
- Extensible payment provider integrations.

---

## Table of Contents

- [Architecture Overview](#architecture-overview)
- [Core Design Principles](#core-design-principles)
- [Technology Stack](#technology-stack)
- [Module Breakdown](#module-breakdown)
- [Merchant Management](#merchant-management)
- [Payment Orchestration](#payment-orchestration)
- [Payment Provider Abstraction](#payment-provider-abstraction)
- [Payment Lifecycle](#payment-lifecycle)
- [Payment Attempts](#payment-attempts)
- [Idempotency](#idempotency)
- [Webhook Infrastructure](#webhook-infrastructure)
- [Reliable Event Processing](#reliable-event-processing)
- [Concurrency and Consistency](#concurrency-and-consistency)
- [Project Structure](#project-structure)
- [Setup and Configuration](#setup-and-configuration)
- [Running with Docker](#running-with-docker)
- [Future Improvements](#future-improvements)

---

## Architecture Overview

FicMart follows a **Modular Monolith architecture** with clear separation of concerns between the domain, application, infrastructure, persistence, and gateway layers.

The objective is to maintain the simplicity of a single deployable application while preserving architectural boundaries that make individual components independently maintainable and replaceable.

### Architectural Layers

| Layer | Responsibility |
|---|---|
| Gateway | HTTP controllers, request handling, and webhook endpoints |
| Application | Use cases, payment orchestration, application services, and ports |
| Domain | Core business models, payment states, domain rules, and exceptions |
| Infrastructure | External payment providers, integrations, routing, validation, and event processing |
| Persistence | Database entities, repositories, and database migrations |

### Architectural Philosophy

The platform follows several important architectural principles:

- **Domain-driven design:** Business rules and payment lifecycle decisions belong to the domain and application layers.
- **Dependency inversion:** The application layer defines interfaces (ports), while infrastructure provides their implementations (adapters).
- **Separation of concerns:** Payment orchestration is separated from provider-specific payment execution.
- **Infrastructure independence:** External providers and event delivery mechanisms can be replaced without rewriting core business logic.
- **Explicit state management:** Payment transitions are controlled rather than represented by loosely managed boolean flags.

The gateway is responsible for coordinating payment operations and maintaining business consistency, while external payment providers are responsible for executing provider-specific financial operations.

---

## Core Design Principles

### 1. Idempotency First

Payment operations must be safe to retry.

A client retrying a payment request should not unintentionally initiate another financial transaction.

FicMart incorporates idempotency mechanisms to prevent duplicate processing and support safe request replay.

### 2. State Machines Over Flags

Payment processing is represented through explicit lifecycle states.

Transitions are controlled by business rules to prevent invalid operations, such as capturing an unsuccessful authorization.

### 3. Provider Agnosticism

The application layer does not depend directly on Stripe, Paystack, or any specific financial institution.

Provider implementations are integrated through application-defined interfaces.

### 4. Failure-Aware Processing

External payment providers are unreliable dependencies.

The platform accounts for network failures, delayed responses, duplicate webhook deliveries, transient errors, and asynchronous payment confirmations.

### 5. Durable Event Processing

Important events must not be lost simply because an external messaging system or downstream consumer becomes unavailable.

FicMart uses persistent event records and outbox-oriented processing to support reliable delivery.

### 6. Concurrency Awareness

Financial operations must account for concurrent requests attempting to modify the same payment or financial resource.

Database transactions, locking strategies, and idempotency controls help maintain consistency.

---

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Primary programming language |
| Spring Boot | Application framework |
| Spring Data JPA | Persistence abstraction |
| Spring Validation | Request validation |
| PostgreSQL | Relational database |
| Redis | Supporting infrastructure for caching and coordination |
| Stripe | Payment provider integration |
| Paystack | Payment provider integration |
| Docker | Containerization |
| Docker Compose | Local infrastructure orchestration |
| Maven | Dependency and build management |

---

## Module Breakdown

FicMart is organized into independent modules with explicit responsibilities.

### 1. Gateway Module

The gateway is the application's external entry point.

Responsibilities:

- Expose payment APIs.
- Handle payment authorization requests.
- Handle payment initiation requests.
- Receive provider webhooks.
- Delegate requests to application services.
- Validate incoming HTTP requests.

Important components:

- `PaymentController`
- `StripeWebhookController`
- `WebhookController`

### 2. Application Module

Contains application use cases and orchestrates communication between the domain and infrastructure.

Responsibilities:

- Payment orchestration.
- Gateway authorization.
- Payment initiation and verification.
- Provider-independent payment execution.
- Retry coordination.

Important components:

- `GatewayAuthorizationService`
- `PaymentProvider`
- `PaymentInitiator`
- `PaymentAuthorizer`
- `PaymentVerifier`
- `PaymentRefunder`

### 3. Domain Module

Contains the core business models, domain rules, enums, and exceptions.

Responsibilities:

- Payment lifecycle representation.
- Payment attempt states.
- Merchant roles and statuses.
- Payment provider types.
- Domain-level validation and business constraints.

Important domain models and enums:

- `Payment`
- `PaymentStatus`
- `PaymentAttemptStatus`
- `PaymentMethod`
- `PaymentProviderType`
- `MerchantStatus`
- `MerchantRole`
- `WebhookEventStatus`
- `WebhookOutboxStatus`
- `OutboxEventStatus`

### 4. Infrastructure Module

Implements external integrations and infrastructure-dependent services.

Responsibilities:

- Stripe integration.
- Paystack integration.
- Payment provider routing.
- Webhook signature validation.
- Webhook payload validation.
- Webhook ingestion and processing.
- Event publishing and delivery.
- Idempotency implementation.

Important components:

- `StripePaymentProvider`
- `PayStackPaymentProvider`
- `PaymentProviderRegistry`
- `PaymentRoutingPolicy`
- `PaymentGateway`
- `PayStackSignatureValidator`
- `PayStackWebhookPayloadValidator`
- `WebhookIngestionService`
- `StripeWebhookProcessor`
- `WebHookEventAuditService`
- `IdempotencyServiceImpl`

### 5. Persistence Module

Responsible for database persistence and repository implementations.

Responsibilities:

- Merchant persistence.
- Payment persistence.
- Payment attempt tracking.
- Idempotency record persistence.
- Webhook event auditing.
- Outbox persistence.

Important entities:

- `Merchant`
- `Payment`
- `PaymentAttempt`
- `IdempotencyEntity`
- `OutboxEventEntity`
- `WebHookOutbox`
- `WebhookEventAudit`
- `StripeWebhookEntity`

---

## Merchant Management

FicMart introduces merchant management as a first-class domain concept.

A merchant represents a business or application integrating with the payment platform to process transactions.

Merchants are independently registered and managed within FicMart.

### Merchant Registration

The merchant registration process establishes a merchant identity within the platform.

A merchant has its own identity, business information, status, and associated authentication credentials.

### Merchant API Credentials

Each merchant receives API credentials that identify and authenticate its integration with FicMart.

Merchant credentials are modeled independently from the merchant entity to separate business identity from authentication and credential lifecycle management.

This separation provides room for:

- API key rotation.
- Credential revocation.
- Credential expiration.
- Multiple credentials per merchant.
- Secure credential management.

API credentials should be stored securely, with secret material hashed rather than persisted in plaintext.

### Merchant Authentication

Merchant authentication allows the platform to establish which merchant is making a payment request.

This is important because every transaction must be associated with the merchant that initiated it.

Conceptually:

`Merchant → Merchant API Credentials → Payment Requests → Payment Records`

Merchant identity also provides the foundation for merchant-specific payment configuration, transaction reporting, and access control.

---

## Payment Orchestration

Payment orchestration is responsible for coordinating the payment lifecycle independently of the underlying payment provider.

Rather than allowing controllers to communicate directly with Stripe or Paystack, requests pass through application-level orchestration services.

The orchestration layer coordinates:

1. Payment request validation.
2. Merchant identification and authorization.
3. Idempotency checks.
4. Payment creation and persistence.
5. Provider selection.
6. Provider-specific payment execution.
7. Payment state transitions.
8. Failure handling.
9. Payment verification and completion.

### Provider Routing

FicMart introduces a provider registry and routing policy to decouple provider selection from payment execution.

Important components:

- `PaymentProviderRegistry`
- `PaymentRoutingPolicy`
- `PaymentGateway`

The registry provides access to registered provider implementations, while the routing policy determines the appropriate provider for a payment request.

This creates an extensible architecture where additional providers can be integrated without changing the central payment orchestration logic.

---

## Payment Provider Abstraction

The payment application interacts with providers through interfaces defined in the application layer.

The provider abstraction is separated into specialized capabilities.

| Interface | Responsibility |
|---|---|
| `PaymentInitiator` | Initiates provider payment transactions |
| `PaymentAuthorizer` | Authorizes payment operations |
| `PaymentVerifier` | Verifies payment transaction status |
| `PaymentRefunder` | Handles payment refunds |
| `PaymentProvider` | Defines the provider-level integration contract |

Provider implementations currently include:

- **Stripe**
- **Paystack**

The infrastructure layer implements these contracts, allowing the application layer to remain independent of provider-specific SDKs, APIs, and response formats.

This architecture also makes it possible to introduce additional payment providers with minimal changes to existing application logic.

---

## Payment Lifecycle

Payment processing is modeled as an explicit lifecycle.

A payment does not automatically become successful simply because an external provider accepted an initiation request.

The platform distinguishes between initiating a transaction, receiving a provider response, verifying the transaction, and completing the payment.

The general lifecycle is:

`CREATED → PENDING → PROCESSING → SUCCESSFUL / FAILED`

The actual transitions depend on the operation and provider response.

### Payment Initiation

When a merchant initiates a payment:

1. The gateway receives the request.
2. The merchant is identified.
3. The request is validated.
4. Idempotency is evaluated.
5. A payment record is created.
6. The orchestration layer selects a provider.
7. The provider receives the initiation request.
8. The provider response is mapped into an application-level result.

### Payment Completion

Payment completion is handled independently of the initial initiation response.

The platform can use provider verification and webhook notifications to establish the final payment outcome.

This distinction is important because a successful API response from a provider does not always mean that the underlying financial transaction has been completed.

---

## Payment Attempts

FicMart introduces a dedicated `PaymentAttempt` model.

A payment attempt represents an individual execution attempt against a payment provider.

This is particularly important when dealing with:

- Provider timeouts.
- Failed authorization attempts.
- Network interruptions.
- Retry operations.
- Multiple provider interactions.

Separating payment records from payment attempts provides better visibility into the execution history of a transaction.

Conceptually:

`Payment → Payment Attempts → Provider Responses`

The payment represents the business transaction, while payment attempts capture individual execution interactions.

---

## Idempotency

Idempotency is one of the central reliability mechanisms in FicMart.

A payment system must account for duplicate requests caused by client retries, network interruptions, gateway timeouts, or repeated submissions.

FicMart uses idempotency records to establish whether an operation has already been processed.

### Core Responsibilities

- Prevent duplicate payment execution.
- Associate requests with idempotency keys.
- Detect conflicting requests using request fingerprints.
- Support safe request retries.
- Preserve processing outcomes.
- Support recovery from interrupted operations.

### Idempotency and Persistence

Idempotency is treated as a durable part of payment processing rather than merely an HTTP caching mechanism.

The persistence layer maintains idempotency records, allowing the application to reason about previously processed operations.

The implementation also incorporates coordination and retry mechanisms to reduce duplicate execution under concurrent requests.

---

## Webhook Infrastructure

Webhooks allow external payment providers to notify FicMart about changes in payment transaction states.

This is essential because payment processing is asynchronous.

A provider may complete a transaction after the initial API request has returned, making webhooks an important source of payment status updates.

FicMart implements webhook infrastructure for Stripe and Paystack.

### Webhook Processing Pipeline

The general processing flow is:

`Provider → Webhook Controller → Signature Validation → Payload Validation → Webhook Ingestion → Event Persistence → Processing`

### Webhook Ingestion

`WebhookIngestionService` handles the ingestion of incoming provider events.

The ingestion process is designed to separate receiving an event from processing its business consequences.

### Signature Validation

Webhook signatures help establish the authenticity and integrity of incoming provider notifications.

FicMart includes provider-specific validation components:

- `PayStackSignatureValidator`
- `PayStackWebhookPayloadValidator`

Stripe webhook processing also incorporates provider-specific event handling and validation.

### Webhook Event Auditing

Webhook events are persisted for traceability and operational visibility.

The `WebhookEventAudit` model and `WebHookEventAuditService` provide a foundation for tracking incoming webhook events and their processing outcomes.

This is useful for:

- Debugging failed webhook processing.
- Investigating duplicate events.
- Auditing provider notifications.
- Understanding processing failures.
- Supporting reconciliation workflows.

### Duplicate Webhook Protection

Webhook delivery is generally at-least-once rather than exactly-once.

Consequently, the same event may be delivered multiple times.

FicMart incorporates event persistence and idempotent processing mechanisms to reduce the risk of duplicate business operations.

---

## Reliable Event Processing

FicMart incorporates the transactional outbox pattern to improve the reliability of event delivery.

The outbox pattern addresses an important distributed systems problem: database state and message publication are separate operations, and either can fail independently.

Instead of relying exclusively on direct message publication, events can be persisted alongside the associated database transaction.

A separate processing mechanism can subsequently publish or process pending events.

### Outbox Responsibilities

- Persist events for asynchronous processing.
- Track event processing states.
- Support retryable event delivery.
- Reduce the risk of lost events.
- Provide visibility into processing failures.

FicMart maintains separate persistence concepts for webhook-related outbox processing and general outbox events.

This establishes a foundation for reliable asynchronous workflows without coupling core payment operations to a particular messaging technology.

---

## Concurrency and Consistency

Financial operations must remain consistent even when multiple requests attempt to modify the same payment concurrently.

FicMart treats concurrency as a core payment engineering concern.

The architecture incorporates:

- Database transactions.
- Persistent idempotency records.
- Payment attempt tracking.
- Explicit payment state transitions.
- Retry mechanisms.
- Outbox-based event persistence.

These mechanisms work together to reduce duplicate execution and prevent inconsistent payment state changes.

The goal is to maintain a consistent internal representation of payment transactions despite unreliable external dependencies and concurrent operations.

---

## Project Structure

The project follows a multi-module Maven structure.

```text
ficmart/
│
├── app/
│   └── gateway/
│       ├── controller/
│       │   ├── PaymentController.java
│       │   ├── StripeWebhookController.java
│       │   └── WebhookController.java
│       └── resources/
│
├── modules/
│   ├── application/
│   │   └── src/main/java/
│   │       └── com/org/application/
│   │           ├── dto/
│   │           ├── ports/
│   │           ├── usecase/
│   │           └── util/
│   │
│   ├── domain/
│   │   └── src/main/java/
│   │       └── com/org/domain/
│   │           ├── dto/
│   │           ├── enums/
│   │           ├── exception/
│   │           └── model/
│   │
│   ├── infrastructure/
│   │   └── src/main/java/
│   │       └── com/org/infrastructure/
│   │           ├── bankClient/
│   │           ├── outbox/
│   │           ├── paystack/
│   │           ├── service/
│   │           ├── stripe/
│   │           └── util/
│   │
│   └── persistence/
│       └── src/main/java/
│           └── com/org/persistence/
│               ├── entities/
│               ├── repository/
│               └── resources/
│                   └── db/migration/
│
├── docker-compose.yml
├── pom.xml
└── README.md
```

---

## Setup and Configuration

### Requirements

- Java 21+
- Maven
- Docker
- Docker Compose
- PostgreSQL
- Redis

### Environment Configuration

Configure the following environment variables according to your local environment and provider credentials.

```properties
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/ficmart
SPRING_DATASOURCE_USERNAME=ficmart
SPRING_DATASOURCE_PASSWORD=your_password

REDIS_HOST=localhost
REDIS_PORT=6379

STRIPE_SECRET_KEY=your_stripe_secret_key
STRIPE_WEBHOOK_SECRET=your_stripe_webhook_secret

PAYSTACK_SECRET_KEY=your_paystack_secret_key
```

Use sandbox credentials for provider development and testing.

Never commit production credentials, API secrets, or webhook signing secrets to version control.

---

## Running with Docker

Build and start the application infrastructure:

```bash
docker compose up --build
```

Stop the containers:

```bash
docker compose down
```

---

## Future Improvements

The architecture is designed to accommodate additional capabilities as the platform evolves.

Potential areas of expansion include:

- Merchant dashboard and transaction analytics.
- Merchant API key rotation and lifecycle management.
- Merchant-specific webhook subscriptions and delivery.
- Additional payment providers.
- Advanced provider routing and failover strategies.
- Payment reconciliation and settlement processing.
- Refund lifecycle management and partial refunds.
- Distributed tracing and observability.
- Automated integration testing using Testcontainers.
- Advanced transaction reporting.
- Role-based merchant dashboard access.

---

## Why FicMart?

FicMart is an exploration of the engineering challenges involved in building reliable financial infrastructure.

The project goes beyond basic CRUD operations and focuses on the difficult parts of payment systems:

- How do you prevent duplicate financial transactions?
- How do you manage payment states across unreliable external providers?
- How do you process asynchronous provider notifications reliably?
- How do you handle concurrent operations without compromising consistency?
- How do you design provider integrations without coupling business logic to external APIs?
- How do you ensure events are not lost when database operations and message delivery fail independently?

These questions inform the architectural decisions behind FicMart.

**The goal is not simply to process payments, but to build a system that can reason about payment execution, failures, retries, and financial consistency.**
