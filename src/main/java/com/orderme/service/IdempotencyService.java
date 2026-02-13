package com.orderme.service;

import com.orderme.exception.IdempotencyException;
import com.orderme.model.IdempotencyRecord;
import com.orderme.repository.IdempotencyRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Production-ready Idempotency Service
 * Prevents duplicate operations for critical transactions like payments
 * 
 * Key Features:
 * - Prevents duplicate payment processing
 * - Returns cached response for duplicate requests
 * - Automatic cleanup of expired records
 * - Thread-safe with database-level uniqueness constraint
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IdempotencyService {

    private final IdempotencyRecordRepository idempotencyRepository;

    @Value("${app.idempotency.ttl-hours:24}")
    private int ttlHours;

    /**
     * Check and retrieve existing idempotency record
     * Returns the cached response if operation was already processed
     */
    @Transactional(readOnly = true)
    public Optional<IdempotencyRecord> checkIdempotency(String idempotencyKey) {
        log.debug("Checking idempotency for key: {}", idempotencyKey);
        
        Optional<IdempotencyRecord> existing = idempotencyRepository.findByIdempotencyKey(idempotencyKey);
        
        if (existing.isPresent()) {
            IdempotencyRecord record = existing.get();
            
            if (record.isExpired()) {
                log.info("Idempotency record expired for key: {}", idempotencyKey);
                return Optional.empty();
            }
            
            log.warn("Duplicate request detected for idempotency key: {}", idempotencyKey);
            return existing;
        }
        
        return Optional.empty();
    }

    /**
     * Record idempotency for a successful operation
     * Stores request and response for future duplicate detection
     */
    @Transactional
    public void recordIdempotency(String idempotencyKey, String requestPath, String httpMethod,
                                   String requestBody, Integer responseStatus, String responseBody, Long userId) {
        try {
            IdempotencyRecord record = IdempotencyRecord.builder()
                    .idempotencyKey(idempotencyKey)
                    .requestPath(requestPath)
                    .httpMethod(httpMethod)
                    .requestBody(requestBody)
                    .responseStatus(responseStatus)
                    .responseBody(responseBody)
                    .userId(userId)
                    .expiresAt(LocalDateTime.now().plusHours(ttlHours))
                    .build();

            idempotencyRepository.save(record);
            log.info("Recorded idempotency for key: {}", idempotencyKey);
            
        } catch (Exception e) {
            // Log but don't fail the request if idempotency recording fails
            log.error("Failed to record idempotency for key: {}", idempotencyKey, e);
        }
    }

    /**
     * Get existing idempotency record by key
     */
    @Transactional(readOnly = true)
    public Optional<IdempotencyRecord> getRecord(String idempotencyKey) {
        return idempotencyRepository.findByIdempotencyKey(idempotencyKey);
    }

    /**
     * Validate idempotency key format
     */
    public boolean isValidIdempotencyKey(String key) {
        return key != null && key.length() >= 16 && key.length() <= 255;
    }

    /**
     * Scheduled cleanup of expired idempotency records
     * Runs every 6 hours to prevent database bloat
     */
    @Scheduled(cron = "0 0 */6 * * *")
    @Transactional
    public void cleanupExpiredRecords() {
        log.info("Starting cleanup of expired idempotency records");
        
        try {
            int deleted = idempotencyRepository.deleteExpiredRecords(LocalDateTime.now());
            log.info("Cleaned up {} expired idempotency records", deleted);
            
        } catch (Exception e) {
            log.error("Failed to cleanup expired idempotency records", e);
        }
    }

    /**
     * Force delete idempotency record (admin operation)
     */
    @Transactional
    public void deleteIdempotencyRecord(String idempotencyKey) {
        idempotencyRepository.findByIdempotencyKey(idempotencyKey)
                .ifPresent(record -> {
                    idempotencyRepository.delete(record);
                    log.info("Deleted idempotency record: {}", idempotencyKey);
                });
    }
}
