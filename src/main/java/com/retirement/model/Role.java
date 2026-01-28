package com.retirement.model;

/**
 * User roles for access control.
 * EMPLOYEE: Standard user who can view/manage their own contributions
 * ADMIN: Administrator who can manage all users and system settings
 */
public enum Role {
    EMPLOYEE,
    ADMIN
}
