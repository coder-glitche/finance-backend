package com.finance.records.security;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Represents the authenticated caller as extracted from gateway-injected headers.
 */
@Getter
@AllArgsConstructor
public class UserPrincipal {
    private final Long userId;
    private final String username;
    private final String role;

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }

    public boolean isAnalystOrAbove() {
        return "ANALYST".equals(role) || "ADMIN".equals(role);
    }

    public boolean isViewer() {
        return "VIEWER".equals(role);
    }
}
