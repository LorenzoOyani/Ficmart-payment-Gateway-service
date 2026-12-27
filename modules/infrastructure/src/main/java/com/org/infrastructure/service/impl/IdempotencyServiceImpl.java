package com.org.infrastructure.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.org.domain.dto.IdempotencyCommand;
import com.org.domain.enums.IdempotencyStatus;
import com.org.domain.exception.IdempotencyIdentityConflictException;
import com.org.domain.model.IdempotencyRecord;
import com.org.domain.model.IdempotencyState;
import com.org.infrastructure.service.IdempotencyService;
import com.org.persistence.entities.IdempotencyEntity;
import com.org.persistence.mapper.IdempotencyMapper;
import com.org.persistence.repository.IdempotencyRepository;
import lombok.RequiredArgsConstructor;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@RequiredArgsConstructor
@Service
public class IdempotencyServiceImpl implements IdempotencyService {

    private static final Duration LOCK_WAIT = Duration.ofSeconds(3);
    private static final Duration LOCK_LEASE = Duration.ofSeconds(10);
    private static final Duration STALE_IN_PROGRESS_AFTER = Duration.ofMinutes(5);

    private static final int STATUS_COMPLETED = 200;
    private static final int STATUS_STALE = 409;
    private static final int STATUS_FAILED = 500;

    private static final Logger LOGGER = LoggerFactory.getLogger(IdempotencyServiceImpl.class);

    private final IdempotencyRepository idempotencyRepository;
    private final IdempotencyMapper idempotencyMapper;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactionTemplate;
    private final RedissonClient redissonClient;

    /**
     * Decides what the caller should do with this request:
     * <ul>
     *   <li>{@code acquired()}   - first time seen, proceed with the operation</li>
     *   <li>{@code replay(body)} - already finished (or declared stale), replay the stored raw JSON body</li>
     *   <li>{@code inProgress()} - another attempt is running, caller should answer 409</li>
     * </ul>
     * A reused key with a different payload throws {@link IdempotencyIdentityConflictException}.
     */
    @Override
    public IdempotencyState begin(IdempotencyCommand command)
            throws IdempotencyIdentityConflictException {

        RLock lock = redissonClient.getLock(buildLockKey(command));
        boolean locked = false;

        try {
            locked = lock.tryLock(
                    LOCK_WAIT.toSeconds(),
                    LOCK_LEASE.toSeconds(),
                    TimeUnit.SECONDS
            );

            if (!locked) {
                return IdempotencyState.inProgress();
            }

            // The unique-constraint violation surfaces at flush/commit, which is AFTER the
            // lambda returns, so it must be caught around execute(), not inside the lambda.
            try {
                return transactionTemplate.execute(status -> beginInTransaction(command));
            } catch (DataIntegrityViolationException ex) {
                LOGGER.debug("idempotency insert raced with another request, treating as in progress");
                return IdempotencyState.inProgress();
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted while acquiring idempotency lock", e);
        } finally {
            if (locked && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    private IdempotencyState beginInTransaction(IdempotencyCommand command) {
        Optional<IdempotencyEntity> existing =
                idempotencyRepository.findByIdempotencyKeyAndOperation(
                        command.merchantId(),
                        command.key(),
                        command.Operation()
                );

        if (existing.isEmpty()) {
            IdempotencyRecord record = IdempotencyRecord.inProgress(
                    command.merchantId(),
                    command.key(),
                    command.requestHash(),
                    command.Operation()
            );
            idempotencyRepository.saveAndFlush(idempotencyMapper.IdempotencyEntityMapper(record));
            return IdempotencyState.acquired();
        }

        IdempotencyRecord record = idempotencyMapper.IdempotencyRecordMapper(existing.get());
        assertSamePayload(record, command);

        if (record.status() == IdempotencyStatus.COMPLETED
                || record.status() == IdempotencyStatus.FAILED) {
            return IdempotencyState.replay(record.responseBody());
        }

        if (isStale(record)) {
            // The previous attempt most likely died mid-flight. For payments, we do NOT
            // silently retry (the bank may already have acted): we record a failure and
            // replay it so the client must use a new key or reconcile first.
            String body = "{\"error\":\"Stale idempotency record detected\"}";
            record.markedFailed(STATUS_STALE, body);
            idempotencyRepository.save(idempotencyMapper.IdempotencyEntityMapper(record));
            return IdempotencyState.replay(body);
        }

        return IdempotencyState.inProgress();
    }

    @Override
    public <T> void complete(IdempotencyCommand command, T response) {
        finish(command, STATUS_COMPLETED, response);
    }

    @Override
    public <T> void fail(IdempotencyCommand command, T response) {
        finish(command, STATUS_FAILED, response);
    }

    private <T> void finish(IdempotencyCommand command, int statusCode, T response) {
        String body = serialize(response);

        transactionTemplate.executeWithoutResult(tx -> {
            IdempotencyEntity entity = idempotencyRepository.findByIdempotencyKeyAndOperation(
                    command.merchantId(),
                    command.key(),
                    command.Operation()
            ).orElseThrow(() -> new IllegalStateException("idempotency record not found"));

            IdempotencyRecord record = idempotencyMapper.IdempotencyRecordMapper(entity);

            if (!Objects.equals(record.requestHash(), command.requestHash())) {
                throw new IllegalStateException("request hash changed between begin and finish");
            }

            if (statusCode == STATUS_COMPLETED) {
                record.markCompleted(statusCode, body);
            } else {
                record.markedFailed(statusCode, body);
            }

            idempotencyRepository.save(idempotencyMapper.IdempotencyEntityMapper(record));
        });
    }

    private void assertSamePayload(IdempotencyRecord record,IdempotencyCommand command)
            throws IdempotencyIdentityConflictException {
        if (!Objects.equals(record.requestHash(), command.requestHash())) {
            throw new IdempotencyIdentityConflictException(
                    "idempotency key reused with a different payload");
        }
    }

    private String buildLockKey(IdempotencyCommand command) {
        return "idem:lock:%s:%s:%s".formatted(
                command.merchantId(),
                command.key(),
                command.Operation()
        );
    }

    private boolean isStale(IdempotencyRecord record) {
        return record.status() == IdempotencyStatus.IN_PROGRESS
                && record.lockedAt() != null
                && record.lockedAt().isBefore(Instant.now().minus(STALE_IN_PROGRESS_AFTER));
    }

    private String serialize(Object response) {
        try {
            return objectMapper.writeValueAsString(response);
        } catch (JsonProcessingException e) {
            LOGGER.error("failed to serialize response", e);
            throw new IllegalStateException("failed to serialize response", e);
        }
    }
}