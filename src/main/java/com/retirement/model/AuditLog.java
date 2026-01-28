package com.retirement.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * AuditLog entity for tracking system changes and user actions.
 * Provides compliance and debugging capabilities.
 */
@Entity
@Table(name = "audit_logs", indexes = {
    @Index(name = "idx_audit_timestamp", columnList = "timestamp"),
    @Index(name = "idx_audit_user", columnList = "userId"),
    @Index(name = "idx_audit_entity", columnList = "entityType, entityId")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * The action that was performed.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AuditAction action;

    /**
     * The type of entity affected (e.g., "Employee", "Contribution").
     */
    @Column(nullable = false)
    private String entityType;

    /**
     * The ID of the entity affected.
     */
    private Long entityId;

    /**
     * The user ID who performed the action.
     */
    private Long userId;

    /**
     * Username for display purposes.
     */
    private String username;

    /**
     * Description of the change.
     */
    @Column(length = 1000)
    private String description;

    /**
     * Previous value (for update operations).
     */
    @Column(length = 2000)
    private String previousValue;

    /**
     * New value (for update operations).
     */
    @Column(length = 2000)
    private String newValue;

    /**
     * IP address of the request (if available).
     */
    private String ipAddress;

    /**
     * Timestamp of the action.
     */
    @Column(nullable = false)
    private LocalDateTime timestamp;

    @PrePersist
    protected void onCreate() {
        if (timestamp == null) {
            timestamp = LocalDateTime.now();
        }
    }

    /**
     * Factory method to create a simple audit log entry.
     */
    public static AuditLog create(AuditAction action, String entityType, Long entityId,
                                   Long userId, String username, String description) {
        return AuditLog.builder()
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .userId(userId)
                .username(username)
                .description(description)
                .timestamp(LocalDateTime.now())
                .build();
    }

    /**
     * Factory method to create an audit log for value changes.
     */
    public static AuditLog createWithValues(AuditAction action, String entityType, Long entityId,
                                            Long userId, String username, String description,
                                            String previousValue, String newValue) {
        return AuditLog.builder()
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
    }
}
