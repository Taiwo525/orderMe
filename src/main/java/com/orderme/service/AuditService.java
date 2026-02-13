package com.orderme.service;

import com.orderme.model.AuditLog;
import com.orderme.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    @Async
    @Transactional
    public void logAction(String action, String entityType, Long entityId, Long userId, String details) {
        try {
            AuditLog auditLog = AuditLog.builder()
                    .action(action)
                    .entityType(entityType)
                    .entityId(entityId)
                    .userId(userId)
                    .changes(details)
                    .timestamp(LocalDateTime.now())
                    .build();

            auditLogRepository.save(auditLog);
            log.debug("Audit log created: {} on {} {}", action, entityType, entityId);

        } catch (Exception e) {
            log.error("Failed to create audit log", e);
        }
    }

    @Async
    @Transactional
    public void logPayment(String action, Long paymentId, Long userId, String details) {
        logAction(action, "PAYMENT", paymentId, userId, details);
    }

    @Async
    @Transactional
    public void logOrder(String action, Long orderId, Long userId, String details) {
        logAction(action, "ORDER", orderId, userId, details);
    }
}
