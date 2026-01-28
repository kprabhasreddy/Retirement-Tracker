package com.retirement.repository;

import com.retirement.model.AuditAction;
import com.retirement.model.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository for AuditLog entity operations.
 * Supports querying audit trails for compliance and debugging.
 */
@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    /**
     * Find audit logs by user ID.
     */
    List<AuditLog> findByUserIdOrderByTimestampDesc(Long userId);

    /**
     * Find audit logs by action type.
     */
    List<AuditLog> findByActionOrderByTimestampDesc(AuditAction action);

    /**
     * Find audit logs by entity type and ID.
     */
    List<AuditLog> findByEntityTypeAndEntityIdOrderByTimestampDesc(
            String entityType, Long entityId);

    /**
     * Find audit logs in a time range.
     */
    List<AuditLog> findByTimestampBetweenOrderByTimestampDesc(
            LocalDateTime start, LocalDateTime end);

    /**
     * Find recent audit logs with pagination.
     */
    Page<AuditLog> findAllByOrderByTimestampDesc(Pageable pageable);

    /**
     * Find audit logs by user in a time range.
     */
    List<AuditLog> findByUserIdAndTimestampBetweenOrderByTimestampDesc(
            Long userId, LocalDateTime start, LocalDateTime end);

    /**
     * Search audit logs by description.
     */
    @Query("SELECT a FROM AuditLog a WHERE " +
           "LOWER(a.description) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "ORDER BY a.timestamp DESC")
    List<AuditLog> searchByDescription(@Param("keyword") String keyword);

    /**
     * Count actions by type in a period (for statistics).
     */
    @Query("SELECT a.action, COUNT(a) FROM AuditLog a " +
           "WHERE a.timestamp BETWEEN :start AND :end " +
           "GROUP BY a.action")
    List<Object[]> countActionsByTypeInPeriod(
            @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    /**
     * Find login audit logs.
     */
    List<AuditLog> findByActionInOrderByTimestampDesc(List<AuditAction> actions);
}
