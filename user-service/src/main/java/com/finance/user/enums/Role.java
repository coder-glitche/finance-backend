package com.finance.user.enums;

/**
 * System roles with escalating permissions:
 *   VIEWER   — read-only dashboard access
 *   ANALYST  — read records + access insights
 *   ADMIN    — full management of records and users
 */
public enum Role {
    VIEWER,
    ANALYST,
    ADMIN
}
