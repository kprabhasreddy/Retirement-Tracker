package com.retirement.model;

/**
 * Types of actions that can be audited.
 */
public enum AuditAction {
    CREATE,
    UPDATE,
    DELETE,
    LOGIN,
    LOGOUT,
    CONTRIBUTION_ADDED,
    CONTRIBUTION_MODIFIED,
    MATCH_CALCULATED,
    VESTING_UPDATED,
    REPORT_GENERATED,
    CSV_IMPORT,
    PASSWORD_CHANGED
}
