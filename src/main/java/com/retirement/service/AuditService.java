package com.retirement.service;

import com.retirement.model.AuditAction;
import com.retirement.model.AuditLog;
import com.retirement.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service for audit logging operations.
 * All audit operations are performed asynchronously to avoid
 * impacting the main transaction performance.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    /**
     * Log an action asynchronously.
     */
    @Async
    @Transactional
    public void logAction(AuditAction action, String entityType, Long entityId,
                          Long userId, String username, String description, String ipAddress) {
        try {
            AuditLog auditLog = AuditLog.builder()
                    .action(action)
                    .entityType(entityType)
                    .entityId(entityId)
                    .userId(userId)
                    .username(username)
                    .description(description)
                    .ipAddress(ipAddress)
                    .timestamp(LocalDateTime.now())
                    .build();

            auditLogRepository.save(auditLog);
            log.debug("Audit logged: {} - {} on {} #{}", action, username, entityType, entityId);
        } catch (Exception e) {
            log.error("Failed to log audit action: {}", e.getMessage(), e);
        }
    }

    /**
     * Log an action with value changes.
     */
    @Async
    @Transactional
    public void logActionWithValues(AuditAction action, String entityType, Long entityId,
                                    Long userId, String username, String description,
                                    String previousValue, String newValue) {
        try {
            AuditLog auditLog = AuditLog.builder()
                    .action(action)
                    .entityType(entityType)
                    .entityId(entityId)
                    .userId(userId)
                    .username(username)
                    .description(description)
                    .previousValue(previousValue)
                    .newValue(newValue)
                    .timestamp(LocalDateTime.now())
                    .build();

            auditLogRepository.save(auditLog);
            log.debug("Audit logged with values: {} - {} on {} #{}", action, username, entityType, entityId);
        } catch (Exception e) {
            log.error("Failed to log audit action: {}", e.getMessage(), e);
        }
    }

    /**
     * Simple action logging without IP address.
     */
    public void logAction(AuditAction action, String entityType, Long entityId,
                          Long userId, String username, String description) {
        logAction(action, entityType, entityId, userId, username, description, null);
    }

    /**
     * Get audit logs for a specific user.
     */
    @Transactional(readOnly = true)
    public List<AuditLog> getAuditLogsByUser(Long userId) {
        return auditLogRepository.findByUserIdOrderByTimestampDesc(userId);
    }

    /**
     * Get audit logs for a specific entity.
     */
    @Transactional(readOnly = true)
    public List<AuditLog> getAuditLogsByEntity(String entityType, Long entityId) {
        return auditLogRepository.findByEntityTypeAndEntityIdOrderByTimestampDesc(entityType, entityId);
    }

    /**
     * Get recent audit logs with pagination.
     */
    @Transactional(readOnly = true)
    public Page<AuditLog> getRecentAuditLogs(Pageable pageable) {
        return auditLogRepository.findAllByOrderByTimestampDesc(pageable);
    }

    /**
     * Get audit logs in a time range.
     */
    @Transactional(readOnly = true)
    public List<AuditLog> getAuditLogsInPeriod(LocalDateTime start, LocalDateTime end) {
        return auditLogRepository.findByTimestampBetweenOrderByTimestampDesc(start, end);
    }

    /**
     * Search audit logs by description keyword.
     */
    @Transactional(readOnly = true)
    public List<AuditLog> searchAuditLogs(String keyword) {
        return auditLogRepository.searchByDescription(keyword);
    }

    /**
     * Get audit logs by action type.
     */
    @Transactional(readOnly = true)
    public List<AuditLog> getAuditLogsByAction(AuditAction action) {
        return auditLogRepository.findByActionOrderByTimestampDesc(action);
    }
}
